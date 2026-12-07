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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayInputStream;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;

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
import org.eclipse.launchbar.ui.controls.internal.ProjectExplorerLinker;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IWorkingSet;
import org.eclipse.ui.PlatformUI;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public class ProjectExplorerLinkerTest {

	private IProject projectA;
	private IProject projectB;
	private IFolder folderA;
	private IFile fileA;

	private PreferenceStore store;
	private FakeLaunchBarManager manager;
	private FakeSelectionService selectionService;
	private ProjectExplorerLinker linker;

	@BeforeEach
	public void setUp() throws CoreException {
		projectA = createProject("linkerTestA"); //$NON-NLS-1$
		projectB = createProject("linkerTestB"); //$NON-NLS-1$
		folderA = projectA.getFolder("src"); //$NON-NLS-1$
		folderA.create(true, true, null);
		fileA = folderA.getFile("main.c"); //$NON-NLS-1$
		fileA.create(new ByteArrayInputStream(new byte[0]), true, null);

		store = new PreferenceStore();
		store.setDefault(Activator.PREF_LINK_PROJECT_EXPLORER, false);
		manager = new FakeLaunchBarManager();
		selectionService = new FakeSelectionService();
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

	// Selection resolution

	@Test
	public void projectFolderAndFileResolveToProject() {
		assertEquals(projectA, ProjectExplorerLinker.getSelectedProject(new StructuredSelection(projectA)));
		assertEquals(projectA, ProjectExplorerLinker.getSelectedProject(new StructuredSelection(folderA)));
		assertEquals(projectA, ProjectExplorerLinker.getSelectedProject(new StructuredSelection(fileA)));
	}

	@Test
	public void severalResourcesInOneProjectResolveToThatProject() {
		ISelection selection = new StructuredSelection(new Object[] { projectA, folderA, fileA });
		assertEquals(projectA, ProjectExplorerLinker.getSelectedProject(selection));
	}

	@Test
	public void selectionSpanningProjectsIsIgnored() {
		ISelection selection = new StructuredSelection(new Object[] { fileA, projectB });
		assertNull(ProjectExplorerLinker.getSelectedProject(selection));
	}

	@Test
	public void emptySelectionIsIgnored() {
		assertNull(ProjectExplorerLinker.getSelectedProject(StructuredSelection.EMPTY));
		assertNull(ProjectExplorerLinker.getSelectedProject(null));
	}

	@Test
	public void closedProjectIsIgnored() throws CoreException {
		projectB.close(null);
		assertNull(ProjectExplorerLinker.getSelectedProject(new StructuredSelection(projectB)));
	}

	@Test
	public void workingSetIsIgnored() {
		IWorkingSet workingSet = PlatformUI.getWorkbench().getWorkingSetManager().createWorkingSet("linkerTestSet", //$NON-NLS-1$
				new IAdaptable[] { projectA });
		assertNull(ProjectExplorerLinker.getSelectedProject(new StructuredSelection(workingSet)));
	}

	@Test
	public void workspaceRootIsIgnored() {
		assertNull(ProjectExplorerLinker
				.getSelectedProject(new StructuredSelection(ResourcesPlugin.getWorkspace().getRoot())));
	}

	@Test
	public void binaryElementIsIgnored() {
		Object binary = new Object();
		assertNull(ProjectExplorerLinker.getSelectedProject(new StructuredSelection(binary), e -> e == binary));
	}

	@Test
	public void elementNestedUnderBinaryIsIgnored() {
		// e.g. a source file listed under a binary in the Binaries node
		Object binary = new Object();
		TreePath underBinary = new TreePath(new Object[] { projectA, binary, fileA });
		assertNull(ProjectExplorerLinker.getSelectedProject(new TreeSelection(underBinary), e -> e == binary));

		// the same file selected from its normal location still links
		TreePath normalPath = new TreePath(new Object[] { projectA, folderA, fileA });
		assertEquals(projectA,
				ProjectExplorerLinker.getSelectedProject(new TreeSelection(normalPath), e -> e == binary));
	}

	// Descriptor choice

	@Test
	public void activeDescriptorOfSelectedProjectIsKept() {
		ILaunchDescriptor activeA = new TestDescriptor("activeA", projectA); //$NON-NLS-1$
		ILaunchDescriptor otherA = new TestDescriptor("otherA", projectA); //$NON-NLS-1$
		assertNull(
				ProjectExplorerLinker.chooseDescriptor(projectA, activeA, new ILaunchDescriptor[] { otherA, activeA }));
	}

	@Test
	public void mostRecentlyUsedDescriptorOfProjectIsChosen() {
		ILaunchDescriptor activeB = new TestDescriptor("activeB", projectB); //$NON-NLS-1$
		ILaunchDescriptor recentA = new TestDescriptor("recentA", projectA); //$NON-NLS-1$
		ILaunchDescriptor olderA = new TestDescriptor("olderA", projectA); //$NON-NLS-1$
		// getLaunchDescriptors() returns descriptors most recently used first
		ILaunchDescriptor[] descriptors = { activeB, recentA, olderA };
		assertSame(recentA, ProjectExplorerLinker.chooseDescriptor(projectA, activeB, descriptors));
	}

	@Test
	public void projectWithoutDescriptorLeavesLaunchBarUnchanged() {
		ILaunchDescriptor activeB = new TestDescriptor("activeB", projectB); //$NON-NLS-1$
		assertNull(ProjectExplorerLinker.chooseDescriptor(projectA, activeB, new ILaunchDescriptor[] { activeB }));
	}

	@Test
	public void descriptorBelongsToProjectThroughMappedResources() {
		ILaunchConfiguration config = launchConfigurationMappedTo(fileA);
		ILaunchDescriptor descriptor = new TestDescriptor("configA", null, config); //$NON-NLS-1$
		assertTrue(ProjectExplorerLinker.belongsTo(descriptor, projectA));
		assertFalse(ProjectExplorerLinker.belongsTo(descriptor, projectB));
	}

	@Test
	public void adaptedProjectTakesPrecedenceOverMappedResources() {
		// adapts to project A, but its launch configuration maps a resource in project B
		ILaunchConfiguration config = launchConfigurationMappedTo(projectB);
		ILaunchDescriptor descriptor = new TestDescriptor("descA", projectA, config); //$NON-NLS-1$
		assertTrue(ProjectExplorerLinker.belongsTo(descriptor, projectA));
		assertFalse(ProjectExplorerLinker.belongsTo(descriptor, projectB));
	}

	// Listener and preference behaviour

	@Test
	public void linkingIsOffByDefault() {
		linker = new ProjectExplorerLinker(selectionService.asService(), manager.asManager(), store);
		linker.start();
		assertTrue(selectionService.listeners.isEmpty());
	}

	@Test
	public void turningLinkingOnDoesNotChangeLaunchBar() {
		linker = new ProjectExplorerLinker(selectionService.asService(), manager.asManager(), store);
		linker.start();
		store.setValue(Activator.PREF_LINK_PROJECT_EXPLORER, true);
		assertEquals(1, selectionService.listeners.size());
		assertTrue(manager.activated.isEmpty());
	}

	@Test
	public void selectionUpdatesLaunchBarWhenLinkingIsOn() {
		ILaunchDescriptor descB = new TestDescriptor("descB", projectB); //$NON-NLS-1$
		ILaunchDescriptor descA = new TestDescriptor("descA", projectA); //$NON-NLS-1$
		manager.descriptors = new ILaunchDescriptor[] { descB, descA };
		manager.active = descB;
		store.setValue(Activator.PREF_LINK_PROJECT_EXPLORER, true);
		linker = new ProjectExplorerLinker(selectionService.asService(), manager.asManager(), store);
		linker.start();

		selectionService.select(new StructuredSelection(fileA));
		assertEquals(List.of(descA), manager.activated);

		// Selecting another resource in the same project changes nothing
		selectionService.select(new StructuredSelection(folderA));
		assertEquals(List.of(descA), manager.activated);
	}

	@Test
	public void turningLinkingOffStopsUpdates() {
		ILaunchDescriptor descA = new TestDescriptor("descA", projectA); //$NON-NLS-1$
		manager.descriptors = new ILaunchDescriptor[] { descA };
		store.setValue(Activator.PREF_LINK_PROJECT_EXPLORER, true);
		linker = new ProjectExplorerLinker(selectionService.asService(), manager.asManager(), store);
		linker.start();

		store.setValue(Activator.PREF_LINK_PROJECT_EXPLORER, false);
		assertTrue(selectionService.listeners.isEmpty());
		assertTrue(manager.activated.isEmpty());
	}

	// Test doubles

	private static ILaunchConfiguration launchConfigurationMappedTo(IResource resource) {
		return (ILaunchConfiguration) Proxy.newProxyInstance(ProjectExplorerLinkerTest.class.getClassLoader(),
				new Class<?>[] { ILaunchConfiguration.class }, (proxy, method, args) -> {
					if (method.getName().equals("getMappedResources")) { //$NON-NLS-1$
						return new IResource[] { resource };
					}
					return null;
				});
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
	}

	/** Records the descriptors made active; other manager methods do nothing. */
	private static class FakeLaunchBarManager {
		ILaunchDescriptor[] descriptors = new ILaunchDescriptor[0];
		ILaunchDescriptor active;
		final List<ILaunchDescriptor> activated = new ArrayList<>();

		ILaunchBarManager asManager() {
			return (ILaunchBarManager) Proxy.newProxyInstance(ProjectExplorerLinkerTest.class.getClassLoader(),
					new Class<?>[] { ILaunchBarManager.class }, (proxy, method, args) -> {
						switch (method.getName()) {
						case "getLaunchDescriptors": //$NON-NLS-1$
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

	/** Records Project Explorer post-selection listeners and lets tests fire selections. */
	private static class FakeSelectionService {
		final List<ISelectionListener> listeners = new ArrayList<>();

		ISelectionService asService() {
			return (ISelectionService) Proxy.newProxyInstance(ProjectExplorerLinkerTest.class.getClassLoader(),
					new Class<?>[] { ISelectionService.class }, (proxy, method, args) -> {
						boolean projectExplorer = args != null && args.length == 2
								&& IPageLayout.ID_PROJECT_EXPLORER.equals(args[0]);
						if (projectExplorer && method.getName().equals("addPostSelectionListener")) { //$NON-NLS-1$
							listeners.add((ISelectionListener) args[1]);
						} else if (projectExplorer && method.getName().equals("removePostSelectionListener")) { //$NON-NLS-1$
							listeners.remove(args[1]);
						}
						return null;
					});
		}

		void select(ISelection selection) {
			for (ISelectionListener listener : new ArrayList<>(listeners)) {
				listener.selectionChanged(null, selection);
			}
		}
	}
}
