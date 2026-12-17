/*******************************************************************************
 * Copyright (c) 2026 Renesas Electronics Europe and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.launchbar.ui.tests.internal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

import org.eclipse.cdt.core.model.IArchive;
import org.eclipse.cdt.core.model.IArchiveContainer;
import org.eclipse.cdt.core.model.IBinary;
import org.eclipse.cdt.core.model.IBinaryContainer;
import org.eclipse.cdt.core.model.ICProject;
import org.eclipse.cdt.core.model.ITranslationUnit;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IAdaptable;
import org.eclipse.core.runtime.PlatformObject;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.jface.preference.PreferenceStore;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.StructuredSelection;
import org.eclipse.jface.viewers.TreePath;
import org.eclipse.jface.viewers.TreeSelection;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.ILaunchDescriptor;
import org.eclipse.launchbar.core.ILaunchDescriptorType;
import org.eclipse.launchbar.ui.controls.internal.Activator;
import org.eclipse.launchbar.ui.controls.internal.SelectionLinker;
import org.eclipse.ui.IEditorInput;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IViewPart;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkingSet;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * JUnit 5 unit tests for {@link SelectionLinker}. The linker is driven through
 * a fake selection service, fake parts and a fake Launch Bar manager, so no
 * workbench UI is involved. The fake selection service calls the linker in the
 * UI thread, as the workbench does.
 * <p>
 * Unless a test sets up its own descriptors, the active descriptor belongs to
 * no project, project A has descriptor {@code descA} and project B has
 * {@code descB}. A selection that resolves to the wrong project therefore
 * activates the wrong descriptor, and one that should be ignored activates
 * nothing.
 */
public class SelectionLinkerTest {

	/** A selection that is not structured, like the text selection of an editor. */
	private static final ISelection TEXT_SELECTION = () -> false;

	private IProject projectA;
	private IProject projectB;
	private IFolder folderA;
	private IFile fileA;
	private IFile fileB;

	private PreferenceStore store;
	private FakeLaunchBarManager manager;
	private FakeSelectionService selectionService;
	private SelectionLinker linker;

	private ILaunchDescriptor other;
	private ILaunchDescriptor descA;
	private ILaunchDescriptor descB;

	@BeforeEach
	public void setUp() throws CoreException {
		projectA = createProject("linkerTestA"); //$NON-NLS-1$
		projectB = createProject("linkerTestB"); //$NON-NLS-1$
		folderA = projectA.getFolder("src"); //$NON-NLS-1$
		folderA.create(true, true, null);
		fileA = folderA.getFile("main.c"); //$NON-NLS-1$
		fileA.create(new ByteArrayInputStream(new byte[0]), true, null);
		fileB = projectB.getFile("main.c"); //$NON-NLS-1$
		fileB.create(new ByteArrayInputStream(new byte[0]), true, null);

		store = new PreferenceStore();
		store.setDefault(Activator.PREF_LINK_WITH_SELECTION, false);
		manager = new FakeLaunchBarManager();
		selectionService = new FakeSelectionService();

		other = new TestDescriptor("other", null); //$NON-NLS-1$
		descA = new TestDescriptor("descA", projectA); //$NON-NLS-1$
		descB = new TestDescriptor("descB", projectB); //$NON-NLS-1$
		manager.descriptors = new ILaunchDescriptor[] { other, descB, descA };
		manager.active = other;
	}

	@AfterEach
	public void tearDown() throws CoreException {
		if (linker != null) {
			linker.dispose();
		}
		projectA.delete(true, true, null);
		projectB.delete(true, true, null);
	}

	private static IProject createProject(String name) throws CoreException {
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(name);
		if (!project.exists()) {
			project.create(null);
		}
		project.open(null);
		return project;
	}

	private void startLinker() {
		linker = new SelectionLinker(selectionService.asService(), manager.asManager(), store);
		linker.start();
	}

	private void startLinking() {
		store.setValue(Activator.PREF_LINK_WITH_SELECTION, true);
		startLinker();
	}

	/**
	 * Selects in a fake view and returns the descriptors made active as a
	 * result.
	 */
	private List<ILaunchDescriptor> select(ISelection selection) {
		return select(view(), selection);
	}

	/**
	 * Selects in the given part and returns the descriptors made active as a
	 * result.
	 */
	private List<ILaunchDescriptor> select(IWorkbenchPart part, ISelection selection) {
		manager.activated.clear();
		selectionService.select(part, selection);
		return new ArrayList<>(manager.activated);
	}

	// Selection in views

	@Test
	public void projectFolderAndFileSwitchToTheirProject() {
		startLinking();
		assertEquals(List.of(descA), select(new StructuredSelection(projectA)));
		manager.active = other;
		assertEquals(List.of(descA), select(new StructuredSelection(folderA)));
		manager.active = other;
		assertEquals(List.of(descA), select(new StructuredSelection(fileA)));
		assertEquals(List.of(descB), select(new StructuredSelection(projectB)));
	}

	@Test
	public void severalResourcesInOneProjectSwitchToThatProject() {
		startLinking();
		assertEquals(List.of(descA), select(new StructuredSelection(new Object[] { projectA, folderA, fileA })));
	}

	@Test
	public void selectionSpanningProjectsIsIgnored() {
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(new Object[] { fileA, projectB })));
	}

	@Test
	public void emptySelectionIsIgnored() {
		startLinking();
		assertEquals(List.of(), select(StructuredSelection.EMPTY));
	}

	@Test
	public void closedProjectIsIgnored() throws CoreException {
		projectB.close(null);
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(projectB)));
	}

	@Test
	public void closedNestedProjectIsIgnored() throws CoreException {
		projectB.close(null);
		startLinking();
		// Project Explorer's hierarchical layout shows a project nested in another
		// project's folder under that folder, even when it is closed
		assertEquals(List.of(), select(new TreeSelection(new TreePath(new Object[] { projectA, folderA, projectB }))));
	}

	@Test
	public void workingSetIsIgnored() {
		IWorkingSet workingSet = PlatformUI.getWorkbench().getWorkingSetManager().createWorkingSet("linkerTestSet", //$NON-NLS-1$
				new IAdaptable[] { projectA });
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(workingSet)));
		// nor does an element without a project under it link to a project
		assertEquals(List.of(), select(new TreeSelection(new TreePath(new Object[] { workingSet, new Object() }))));
	}

	@Test
	public void workspaceRootIsIgnored() {
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(ResourcesPlugin.getWorkspace().getRoot())));
	}

	@Test
	public void elementWithoutProjectIsIgnored() {
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(new Object())));
		assertEquals(List.of(), select(new TreeSelection(new TreePath(new Object[] { new Object() }))));
	}

	@Test
	public void cdtElementOfProjectSwitchesToIt() {
		// Shows that the CDT element doubles below adapt to a file of project A
		startLinking();
		assertEquals(List.of(descA), select(new StructuredSelection(cdtElement(ITranslationUnit.class, fileA))));
	}

	@Test
	public void cdtElementOutsideWorkspaceSwitchesToItsProject() {
		startLinking();
		assertEquals(List.of(descA), select(new StructuredSelection(externalHeader(projectA))));
	}

	@Test
	public void includesNodeSwitchesToItsProject() {
		startLinking();
		assertEquals(List.of(descA), select(new StructuredSelection(includesNode(projectA))));
	}

	@Test
	public void elementUnderIncludesSwitchesToItsProject() {
		startLinking();
		// e.g. an include folder, which adapts to nothing, under the Includes node
		Object includeFolder = new Object();
		assertEquals(List.of(descA), select(
				new TreeSelection(new TreePath(new Object[] { projectA, includesNode(projectA), includeFolder }))));
	}

	@Test
	public void binaryElementsAreIgnored() {
		startLinking();
		for (Class<?> type : List.of(IBinary.class, IBinaryContainer.class, IArchive.class, IArchiveContainer.class)) {
			assertEquals(List.of(), select(new StructuredSelection(cdtElement(type, fileA))), type.getSimpleName());
		}
	}

	@Test
	public void elementNestedUnderBinaryIsIgnored() {
		startLinking();
		// e.g. a source file listed under a binary in the Binaries node
		Object binary = cdtElement(IBinary.class, fileA);
		assertEquals(List.of(), select(new TreeSelection(new TreePath(new Object[] { projectA, binary, fileA }))));

		// the same file selected from its normal location still links
		assertEquals(List.of(descA),
				select(new TreeSelection(new TreePath(new Object[] { projectA, folderA, fileA }))));
	}

	// Editors

	@Test
	public void editorSwitchesToProjectOfItsFile() {
		startLinking();
		assertEquals(List.of(descA), select(editor(fileA), TEXT_SELECTION));
		assertEquals(List.of(descB), select(editor(fileB), TEXT_SELECTION));
	}

	@Test
	public void editorWithEmptySelectionSwitchesToProjectOfItsFile() {
		startLinking();
		assertEquals(List.of(descA), select(editor(fileA), StructuredSelection.EMPTY));
	}

	@Test
	public void editorOfHeaderFromIncludeFolderSwitchesToItsProject() {
		// CDT's editor input for such a header adapts to its translation unit
		startLinking();
		assertEquals(List.of(descA), select(editor(externalHeader(projectA)), TEXT_SELECTION));
	}

	@Test
	public void editorOfFileOutsideWorkspaceIsIgnored() {
		startLinking();
		assertEquals(List.of(), select(editor(null), TEXT_SELECTION));
	}

	@Test
	public void textSelectionOfViewIsIgnored() {
		// e.g. the Console
		startLinking();
		assertEquals(List.of(), select(view(), TEXT_SELECTION));
	}

	@Test
	public void selectionAfterChoosingInLaunchBarLinksAgain() {
		startLinking();
		assertEquals(List.of(descA), select(editor(fileA), TEXT_SELECTION));

		// The user then chooses project B's descriptor in the Launch Bar
		manager.active = descB;

		// Clicking in the editor of project A again, or activating it, which
		// sends its selection again, links back to project A
		assertEquals(List.of(descA), select(editor(fileA), TEXT_SELECTION));
	}

	// Descriptor choice

	@Test
	public void activeDescriptorOfSelectedProjectIsKept() {
		ILaunchDescriptor otherA = new TestDescriptor("otherA", projectA); //$NON-NLS-1$
		manager.descriptors = new ILaunchDescriptor[] { otherA, descA };
		manager.active = descA;
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(fileA)));
		// the usual case while working in one project, so the descriptors are not
		// even listed
		assertEquals(0, manager.descriptorListings);
	}

	@Test
	public void mostRecentlyUsedDescriptorOfProjectIsChosen() {
		ILaunchDescriptor recentA = new TestDescriptor("recentA", projectA); //$NON-NLS-1$
		ILaunchDescriptor olderA = new TestDescriptor("olderA", projectA); //$NON-NLS-1$
		// getLaunchDescriptors() returns descriptors most recently used first
		manager.descriptors = new ILaunchDescriptor[] { descB, recentA, olderA };
		manager.active = descB;
		startLinking();
		assertEquals(List.of(recentA), select(new StructuredSelection(fileA)));
	}

	@Test
	public void projectWithoutDescriptorLeavesLaunchBarUnchanged() {
		manager.descriptors = new ILaunchDescriptor[] { other, descB };
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(fileA)));
	}

	@Test
	public void descriptorBelongsToProjectThroughMappedResources() {
		ILaunchDescriptor configA = new TestDescriptor("configA", null, launchConfigurationMappedTo(fileA)); //$NON-NLS-1$
		manager.descriptors = new ILaunchDescriptor[] { other, configA };
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(projectB)));
		assertEquals(List.of(configA), select(new StructuredSelection(projectA)));
	}

	@Test
	public void adaptedProjectTakesPrecedenceOverMappedResources() {
		// adapts to project A, but its launch configuration maps a resource in project B
		ILaunchDescriptor mixed = new TestDescriptor("mixed", projectA, launchConfigurationMappedTo(projectB)); //$NON-NLS-1$
		manager.descriptors = new ILaunchDescriptor[] { other, mixed };
		startLinking();
		assertEquals(List.of(), select(new StructuredSelection(projectB)));
		assertEquals(List.of(mixed), select(new StructuredSelection(projectA)));
	}

	// Listener and preference behaviour

	@Test
	public void linkingIsOffByDefault() {
		startLinker();
		assertTrue(selectionService.listeners.isEmpty());
	}

	@Test
	public void turningLinkingOnDoesNotChangeLaunchBar() {
		startLinker();
		store.setValue(Activator.PREF_LINK_WITH_SELECTION, true);
		assertEquals(1, selectionService.listeners.size());
		assertTrue(manager.activated.isEmpty());
	}

	@Test
	public void selectionUpdatesLaunchBarWhenLinkingIsOn() {
		manager.active = descB;
		startLinking();

		assertEquals(List.of(descA), select(new StructuredSelection(fileA)));

		// Selecting another resource in the same project changes nothing
		assertEquals(List.of(), select(new StructuredSelection(folderA)));
	}

	@Test
	public void turningLinkingOffStopsUpdates() {
		startLinking();

		store.setValue(Activator.PREF_LINK_WITH_SELECTION, false);
		assertTrue(selectionService.listeners.isEmpty());
		assertTrue(manager.activated.isEmpty());
	}

	// Test doubles

	/**
	 * Returns a proxy of the given type that answers {@code equals},
	 * {@code hashCode} and {@code toString} itself and other methods with the
	 * given handler, or with {@code false} or {@code null} if that returns
	 * {@code null}.
	 */
	private static <T> T fake(Class<T> type, String name, InvocationHandler handler) {
		return type.cast(Proxy.newProxyInstance(SelectionLinkerTest.class.getClassLoader(), new Class<?>[] { type },
				(proxy, method, args) -> {
					switch (method.getName()) {
					case "equals": //$NON-NLS-1$
						return proxy == args[0];
					case "hashCode": //$NON-NLS-1$
						return System.identityHashCode(proxy);
					case "toString": //$NON-NLS-1$
						return name;
					default:
						Object result = handler.invoke(proxy, method, args);
						return result == null && method.getReturnType() == boolean.class ? Boolean.FALSE : result;
					}
				}));
	}

	private static ILaunchConfiguration launchConfigurationMappedTo(IResource resource) {
		IResource[] mappedResources = { resource };
		return fake(ILaunchConfiguration.class, "configuration", //$NON-NLS-1$
				(proxy, method, args) -> method.getName().equals("getMappedResources") ? mappedResources : null); //$NON-NLS-1$
	}

	/**
	 * Returns an element of the given CDT model type that adapts to the
	 * resource, as real CDT elements do.
	 */
	private static Object cdtElement(Class<?> type, IResource resource) {
		return fake(type, type.getSimpleName() + " " + resource.getName(), (proxy, method, args) -> { //$NON-NLS-1$
			switch (method.getName()) {
			case "getAdapter": //$NON-NLS-1$
				return ((Class<?>) args[0]).isInstance(resource) ? resource : null;
			case "getResource": //$NON-NLS-1$
				return resource;
			default:
				return null;
			}
		});
	}

	private static ICProject cProject(IProject project) {
		return fake(ICProject.class, "C project " + project.getName(), //$NON-NLS-1$
				(proxy, method, args) -> method.getName().equals("getProject") ? project : null); //$NON-NLS-1$
	}

	/**
	 * Returns an element like a C/C++ project's Includes node, which adapts to
	 * the C/C++ project only.
	 */
	private static Object includesNode(IProject project) {
		ICProject cProject = cProject(project);
		return fake(IAdaptable.class, "Includes", //$NON-NLS-1$
				(proxy, method, args) -> args[0] == ICProject.class ? cProject : null);
	}

	private static IViewPart view() {
		return fake(IViewPart.class, "view", (proxy, method, args) -> null); //$NON-NLS-1$
	}

	/**
	 * Returns an editor whose input adapts to the given element, such as a
	 * workspace file, or to nothing if {@code element} is {@code null}, like the
	 * input of a file outside the workspace.
	 */
	private static IEditorPart editor(Object element) {
		IEditorInput input = fake(IEditorInput.class, "input", (proxy, method, args) -> { //$NON-NLS-1$
			if (method.getName().equals("getAdapter") && ((Class<?>) args[0]).isInstance(element)) { //$NON-NLS-1$
				return element;
			}
			return null;
		});
		return fake(IEditorPart.class, "editor", //$NON-NLS-1$
				(proxy, method, args) -> method.getName().equals("getEditorInput") ? input : null); //$NON-NLS-1$
	}

	/**
	 * Returns a header in an include folder of the project, which has no
	 * workspace resource.
	 */
	private static ITranslationUnit externalHeader(IProject project) {
		ICProject cProject = cProject(project);
		return fake(ITranslationUnit.class, "header.h", //$NON-NLS-1$
				(proxy, method, args) -> method.getName().equals("getCProject") ? cProject : null); //$NON-NLS-1$
	}

	private static class TestDescriptor extends PlatformObject implements ILaunchDescriptor {
		private final String name;
		private final IProject project;
		private final ILaunchConfiguration configuration;

		TestDescriptor(String name, IProject project) {
			this(name, project, null);
		}

		TestDescriptor(String name, IProject project, ILaunchConfiguration configuration) {
			this.name = name;
			this.project = project;
			this.configuration = configuration;
		}

		@Override
		public String getName() {
			return name;
		}

		@Override
		public ILaunchDescriptorType getType() {
			return null;
		}

		@Override
		public <T> T getAdapter(Class<T> adapter) {
			if (adapter == IProject.class && project != null) {
				return adapter.cast(project);
			}
			if (adapter == ILaunchConfiguration.class && configuration != null) {
				return adapter.cast(configuration);
			}
			return super.getAdapter(adapter);
		}

		@Override
		public String toString() {
			return name;
		}
	}

	/** Records the descriptors made active; other manager methods do nothing. */
	private static class FakeLaunchBarManager {
		ILaunchDescriptor[] descriptors = new ILaunchDescriptor[0];
		ILaunchDescriptor active;
		int descriptorListings;
		final List<ILaunchDescriptor> activated = new ArrayList<>();

		ILaunchBarManager asManager() {
			return fake(ILaunchBarManager.class, "manager", (proxy, method, args) -> { //$NON-NLS-1$
				switch (method.getName()) {
				case "getLaunchDescriptors": //$NON-NLS-1$
					descriptorListings++;
					return descriptors;
				case "getActiveLaunchDescriptor": //$NON-NLS-1$
					return active;
				case "setActiveLaunchDescriptor": //$NON-NLS-1$
					active = (ILaunchDescriptor) args[0];
					activated.add(active);
					return null;
				default:
					return null;
				}
			});
		}
	}

	/**
	 * Records the post-selection listeners of the whole window, not those of a
	 * single part, and lets tests fire selections.
	 */
	private static class FakeSelectionService {
		final List<ISelectionListener> listeners = new ArrayList<>();

		ISelectionService asService() {
			return fake(ISelectionService.class, "selection service", (proxy, method, args) -> { //$NON-NLS-1$
				boolean window = args != null && args.length == 1;
				if (window && method.getName().equals("addPostSelectionListener")) { //$NON-NLS-1$
					listeners.add((ISelectionListener) args[0]);
				} else if (window && method.getName().equals("removePostSelectionListener")) { //$NON-NLS-1$
					listeners.remove(args[0]);
				}
				return null;
			});
		}

		void select(IWorkbenchPart part, ISelection selection) {
			PlatformUI.getWorkbench().getDisplay().syncExec(() -> {
				for (ISelectionListener listener : new ArrayList<>(listeners)) {
					listener.selectionChanged(part, selection);
				}
			});
		}
	}
}
