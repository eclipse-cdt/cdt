/*******************************************************************************
 * Copyright (c) 2026 Renesas Electronics Europe.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.launchbar.ui.tests.internal;

import static org.eclipse.swtbot.eclipse.finder.matchers.WidgetMatcherFactory.withPartName;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.allOf;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.widgetOfType;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.withTooltip;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;

import org.eclipse.core.filesystem.EFS;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IFolder;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationType;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.launchbar.core.ILaunchBarListener;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.ILaunchDescriptor;
import org.eclipse.launchbar.ui.controls.internal.Activator;
import org.eclipse.launchbar.ui.controls.internal.CLaunchButton;
import org.eclipse.launchbar.ui.controls.internal.Messages;
import org.eclipse.swt.SWT;
import org.eclipse.swt.custom.StyledText;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTree;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

/**
 * SWTBot tests (run with JUnit 5) for linking the Launch Bar with the workbench
 * selection, end to end: they select items in the real Project Explorer,
 * activate real editors and views, and check the real Launch Bar.
 * <p>
 * The projects are plain projects, so no CDT is needed. Their Launch Bar
 * entries come from launch configurations mapped to the project, as for
 * Managed Build and Java projects. Project A has two entries, project B one and
 * project C none.
 * <p>
 * After every test, no launch configuration may have been created or deleted
 * and nothing may have been launched.
 * <p>
 * The IDs in the test comments, such as S1 or T2, are those of the test matrix
 * in <a href="https://github.com/eclipse-cdt/cdt/issues/1590">issue #1590</a>.
 */
@Timeout(value = 3, unit = TimeUnit.MINUTES)
public class SelectionLinkingTest {

	private static final String PROJECT_A = "linkingA"; //$NON-NLS-1$
	private static final String PROJECT_B = "linkingB"; //$NON-NLS-1$
	private static final String PROJECT_C = "linkingC"; //$NON-NLS-1$
	private static final String FOLDER = "src"; //$NON-NLS-1$
	private static final String FILE_1 = "one.txt"; //$NON-NLS-1$
	private static final String FILE_2 = "two.txt"; //$NON-NLS-1$
	private static final byte[] TWO_LINES = "line 1\nline 2\n".getBytes(StandardCharsets.UTF_8); //$NON-NLS-1$
	private static final String TEXT_EDITOR = "org.eclipse.ui.DefaultTextEditor"; //$NON-NLS-1$
	private static final String CONSOLE_VIEW = "org.eclipse.ui.console.ConsoleView"; //$NON-NLS-1$

	/**
	 * How long to wait before checking that a selection did not change the Launch
	 * Bar. Project Explorer sends the selection to the linker up to 500 ms after
	 * it changes.
	 */
	private static final long QUIET_PERIOD_MS = 1500;

	private static SWTWorkbenchBot bot;
	private static ILaunchBarManager manager;

	private IPreferenceStore store;
	private final List<IProject> projects = new ArrayList<>();
	private final List<ILaunchConfiguration> configurations = new ArrayList<>();
	private ILaunchDescriptor entryA1;
	private ILaunchDescriptor entryA2;
	private ILaunchDescriptor entryB;
	private int configurationCount;
	private int launchCount;
	private final AtomicInteger entryChanges = new AtomicInteger();
	private final ILaunchBarListener entryListener = new ILaunchBarListener() {
		@Override
		public void activeLaunchDescriptorChanged(ILaunchDescriptor descriptor) {
			entryChanges.incrementAndGet();
		}
	};

	@BeforeAll
	public static void beforeClass() {
		SWTBotPreferences.KEYBOARD_LAYOUT = "EN_US"; //$NON-NLS-1$
		SWTBotPreferences.TIMEOUT = 10000;
		bot = new SWTWorkbenchBot();
		manager = Activator.getService(ILaunchBarManager.class);
	}

	@BeforeEach
	public void before() throws CoreException {
		bot.resetWorkbench();
		for (SWTBotView view : bot.views(withPartName("Welcome"))) { //$NON-NLS-1$
			view.close();
		}
		store = Activator.getDefault().getPreferenceStore();
		store.setToDefault(Activator.PREF_LINK_WITH_SELECTION);

		IProject projectA = createProject(PROJECT_A);
		IFolder folder = projectA.getFolder(FOLDER);
		folder.create(true, true, null);
		folder.getFile(FILE_1).create(new ByteArrayInputStream(TWO_LINES), true, null);
		folder.getFile(FILE_2).create(new ByteArrayInputStream(new byte[0]), true, null);
		IProject projectB = createProject(PROJECT_B);
		projectB.getFile(FILE_1).create(new ByteArrayInputStream(TWO_LINES), true, null);
		createProject(PROJECT_C);

		entryA1 = createEntry(PROJECT_A + " one", projectA); //$NON-NLS-1$
		entryA2 = createEntry(PROJECT_A + " two", projectA); //$NON-NLS-1$
		entryB = createEntry(PROJECT_B, projectB);
		// Make A1 the most recently used entry of project A, and B the active entry
		activate(entryA1);
		activate(entryB);

		ILaunchManager launchManager = DebugPlugin.getDefault().getLaunchManager();
		configurationCount = launchManager.getLaunchConfigurations().length;
		launchCount = launchManager.getLaunches().length;

		UIThreadRunnable.syncExec(() -> {
			try {
				PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage()
						.showView(IPageLayout.ID_PROJECT_EXPLORER);
			} catch (PartInitException e) {
				throw new IllegalStateException(e);
			}
		});
		manager.addListener(entryListener);
	}

	@AfterEach
	public void after() throws CoreException {
		manager.removeListener(entryListener);
		setLinking(false);
		setLaunchBarEnabled(true);
		try {
			ILaunchManager launchManager = DebugPlugin.getDefault().getLaunchManager();
			assertEquals(configurationCount, launchManager.getLaunchConfigurations().length,
					"linking must not create or delete launch configurations"); //$NON-NLS-1$
			assertEquals(launchCount, launchManager.getLaunches().length, "linking must not launch anything"); //$NON-NLS-1$
		} finally {
			for (ILaunchConfiguration configuration : configurations) {
				configuration.delete();
			}
			for (IProject project : projects) {
				project.delete(true, true, null);
			}
		}
	}

	/**
	 * S1, P4: selecting a project switches to its most recently used entry, and
	 * the entry used most recently changes which one that is.
	 */
	@Test
	public void selectingProjectSwitchesToItsMostRecentlyUsedEntry() throws CoreException {
		activate(entryA2);
		activate(entryB);
		setLinking(true);
		select(PROJECT_A);
		waitForActive(entryA2);

		activate(entryA1);
		activate(entryB);
		select(PROJECT_A);
		waitForActive(entryA1);
	}

	/**
	 * S2: selecting a folder or file switches to an entry of the project that
	 * contains it.
	 */
	@Test
	public void selectingFolderOrFileSwitchesToItsProject() throws CoreException {
		activate(entryB);
		setLinking(true);
		select(PROJECT_A, FOLDER);
		waitForActive(entryA1);

		select(PROJECT_B, FILE_1);
		waitForActive(entryB);

		select(PROJECT_A, FOLDER, FILE_2);
		waitForActive(entryA1);
	}

	/**
	 * S3: selecting several resources of one project switches to that project.
	 */
	@Test
	public void selectingSeveralResourcesOfOneProjectSwitchesToIt() throws CoreException {
		activate(entryB);
		setLinking(true);
		node(PROJECT_A, FOLDER).expand().select(FILE_1, FILE_2);
		waitForActive(entryA1);
	}

	/**
	 * S4: selecting resources of two projects does not change the Launch Bar.
	 */
	@Test
	public void selectingTwoProjectsLeavesLaunchBarUnchanged() throws CoreException {
		activate(entryB);
		setLinking(true);
		// Like a user, SWTBot clicks the first project and Ctrl+clicks the second, so
		// the first click alone selects project B, whose entry is already active
		projectExplorerTree().select(PROJECT_B, PROJECT_A);
		assertActiveStays(entryB);
	}

	/**
	 * S5: selecting a closed project does not change the Launch Bar, even though
	 * the project has an entry.
	 */
	@Test
	public void selectingClosedProjectLeavesLaunchBarUnchanged() throws CoreException {
		activate(entryA1);
		ResourcesPlugin.getWorkspace().getRoot().getProject(PROJECT_B).close(null);
		setLinking(true);
		select(PROJECT_B);
		assertActiveStays(entryA1);
	}

	/**
	 * S7: clearing the selection does not change the Launch Bar.
	 */
	@Test
	public void emptySelectionLeavesLaunchBarUnchanged() throws CoreException {
		setLinking(true);
		select(PROJECT_A);
		waitForActive(entryA1);
		projectExplorerTree().unselect();
		assertActiveStays(entryA1);
	}

	/**
	 * S8: moving between resources of the project of the current entry keeps the
	 * entry and does not even set it again.
	 */
	@Test
	public void movingWithinProjectDoesNotChangeEntry() throws CoreException {
		activate(entryA2);
		setLinking(true);
		entryChanges.set(0);
		select(PROJECT_A);
		select(PROJECT_A, FOLDER);
		select(PROJECT_A, FOLDER, FILE_1);
		select(PROJECT_A, FOLDER, FILE_2);
		assertActiveStays(entryA2);
		assertEquals(0, entryChanges.get(), "the Launch Bar entry must not be set again"); //$NON-NLS-1$
	}

	/**
	 * P5, S9: selecting a project with no entry does not change the Launch Bar.
	 */
	@Test
	public void selectingProjectWithoutEntryLeavesLaunchBarUnchanged() throws CoreException {
		activate(entryB);
		setLinking(true);
		select(PROJECT_C);
		assertActiveStays(entryB);
	}

	/**
	 * S10: while linking is off, which is the default, selections do not change
	 * the Launch Bar.
	 */
	@Test
	public void selectionsDoNotChangeLaunchBarWhileLinkingIsOff() throws CoreException {
		activate(entryB);
		select(PROJECT_A);
		select(PROJECT_A, FOLDER, FILE_1);
		assertActiveStays(entryB);

		setLinking(true);
		select(PROJECT_A);
		waitForActive(entryA1);
		setLinking(false);
		select(PROJECT_B);
		assertActiveStays(entryA1);
	}

	/**
	 * S11: turning linking on does not change the Launch Bar, even though another
	 * project is selected; the next selection does.
	 */
	@Test
	public void turningLinkingOnWaitsForNextSelection() throws CoreException {
		activate(entryB);
		select(PROJECT_A);
		setLinking(true);
		assertActiveStays(entryB);

		select(PROJECT_A, FOLDER);
		waitForActive(entryA1);
	}

	/**
	 * While the Launch Bar is disabled, selections do not change the active entry.
	 * When it is enabled again, linking works again.
	 */
	@Test
	public void noLinkingWhileLaunchBarIsDisabled() throws CoreException {
		activate(entryB);
		setLinking(true);
		setLaunchBarEnabled(false);
		select(PROJECT_A);
		assertActiveStays(entryB);

		setLaunchBarEnabled(true);
		// Wait for the Launch Bar to be shown again
		bot.widget(allOf(widgetOfType(CLaunchButton.class), withTooltip(Messages.LaunchBarControl_LinkWithSelection)));
		select(PROJECT_B);
		select(PROJECT_A);
		waitForActive(entryA1);
	}

	/**
	 * Activating Project Explorer again, after another view, sends its selection
	 * again, which links as a selection does. A view that gives no project, such
	 * as Problems, leaves the entry chosen in the Launch Bar unchanged.
	 */
	@Test
	public void reactivatingProjectExplorerLinksToItsSelection() throws CoreException {
		activate(entryB);
		setLinking(true);
		select(PROJECT_A, FOLDER, FILE_1);
		waitForActive(entryA1);

		// The user then chooses project B's entry in the Launch Bar
		activate(entryB);

		showView(IPageLayout.ID_PROBLEM_VIEW);
		assertActiveStays(entryB);

		projectExplorerTree();
		waitForActive(entryA1);
	}

	/**
	 * Activating the editor of a file switches to the entry of the file's
	 * project, as clicking its tab does.
	 */
	@Test
	public void activatingEditorsOfTwoProjectsSwitchesEntry() throws CoreException {
		IEditorPart editorA = openEditor(fileA1());
		IEditorPart editorB = openEditor(fileB());
		setLinking(true);

		activateEditor(editorA);
		waitForActive(entryA1);
		activateEditor(editorB);
		waitForActive(entryB);
		activateEditor(editorA);
		waitForActive(entryA1);
	}

	/**
	 * An entry chosen in the Launch Bar while an editor is active stays until the
	 * next selection; moving the caret in the editor then links again.
	 */
	@Test
	public void entryChosenInLaunchBarStaysUntilCaretMoves() throws CoreException {
		IEditorPart editorA = openEditor(fileA1());
		setLinking(true);
		activateEditor(editorA);
		waitForActive(entryA1);

		activate(entryB);
		assertActiveStays(entryB);

		moveCaretToNextLine(bot.activeEditor().toTextEditor().getStyledText().widget);
		waitForActive(entryA1);
	}

	/**
	 * Views that give no project, such as the Console and Problems views, leave
	 * the Launch Bar unchanged.
	 */
	@Test
	public void consoleAndProblemsViewsLeaveLaunchBarUnchanged() throws CoreException {
		IEditorPart editorA = openEditor(fileA1());
		setLinking(true);
		activateEditor(editorA);
		waitForActive(entryA1);
		activate(entryB);

		showView(CONSOLE_VIEW);
		assertActiveStays(entryB);
		showView(IPageLayout.ID_PROBLEM_VIEW);
		assertActiveStays(entryB);
	}

	/** An editor of a file outside the workspace leaves the Launch Bar unchanged. */
	@Test
	public void editorOfFileOutsideWorkspaceLeavesLaunchBarUnchanged() throws CoreException, IOException {
		Path external = Files.createTempFile("linking", ".txt"); //$NON-NLS-1$ //$NON-NLS-2$
		try {
			Files.write(external, TWO_LINES);
			IEditorPart editorA = openEditor(fileA1());
			setLinking(true);
			activateEditor(editorA);
			waitForActive(entryA1);
			activate(entryB);

			IEditorPart[] editor = new IEditorPart[1];
			UIThreadRunnable.syncExec(() -> {
				try {
					editor[0] = IDE.openEditorOnFileStore(activePage(), EFS.getStore(external.toUri()));
				} catch (CoreException e) {
					throw new IllegalStateException(e);
				}
			});
			assertActiveStays(entryB);
			UIThreadRunnable.syncExec(() -> activePage().closeEditor(editor[0], false));
		} finally {
			Files.deleteIfExists(external);
		}
	}

	/**
	 * Moves the caret to the next line and sends the key release that follows, as
	 * pressing the Down key does; the text viewer sends its selection when a key
	 * is released. The event goes to the widget rather than through the operating
	 * system, so that the test does not need keyboard focus.
	 */
	private static void moveCaretToNextLine(StyledText text) {
		UIThreadRunnable.syncExec(() -> {
			int line = text.getLineAtOffset(text.getCaretOffset());
			text.setCaretOffset(text.getOffsetAtLine(line + 1));
			Event event = new Event();
			event.keyCode = SWT.ARROW_DOWN;
			text.notifyListeners(SWT.KeyUp, event);
		});
	}

	private static IFile fileA1() {
		return ResourcesPlugin.getWorkspace().getRoot().getProject(PROJECT_A).getFolder(FOLDER).getFile(FILE_1);
	}

	private static IFile fileB() {
		return ResourcesPlugin.getWorkspace().getRoot().getProject(PROJECT_B).getFile(FILE_1);
	}

	private static IWorkbenchPage activePage() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	/** Opens the file in the text editor, without activating it. */
	private static IEditorPart openEditor(IFile file) {
		IEditorPart[] editor = new IEditorPart[1];
		UIThreadRunnable.syncExec(() -> {
			try {
				editor[0] = IDE.openEditor(activePage(), file, TEXT_EDITOR, false);
			} catch (PartInitException e) {
				throw new IllegalStateException(e);
			}
		});
		return editor[0];
	}

	/** Activates the editor, as clicking its tab does. */
	private static void activateEditor(IEditorPart editor) {
		UIThreadRunnable.syncExec(() -> activePage().activate(editor));
	}

	private static void showView(String id) {
		UIThreadRunnable.syncExec(() -> {
			try {
				PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage().showView(id);
			} catch (PartInitException e) {
				throw new IllegalStateException(e);
			}
		});
	}

	private IProject createProject(String name) throws CoreException {
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(name);
		if (!project.exists()) {
			project.create(null);
		}
		project.open(null);
		projects.add(project);
		return project;
	}

	/**
	 * Creates a launch configuration mapped to the project, and returns the Launch
	 * Bar entry the Launch Bar makes for it.
	 */
	private ILaunchDescriptor createEntry(String name, IProject project) throws CoreException {
		ILaunchConfigurationType type = DebugPlugin.getDefault().getLaunchManager()
				.getLaunchConfigurationType("org.eclipse.pde.ui.RuntimeWorkbench"); //$NON-NLS-1$
		ILaunchConfigurationWorkingCopy wc = type.newInstance(null, name);
		wc.setMappedResources(new IResource[] { project });
		ILaunchConfiguration configuration = wc.doSave();
		configurations.add(configuration);
		ILaunchDescriptor[] entry = new ILaunchDescriptor[1];
		waitFor(() -> {
			entry[0] = entryFor(configuration);
			return entry[0] != null;
		}, "no Launch Bar entry for " + name); //$NON-NLS-1$
		return entry[0];
	}

	private static ILaunchDescriptor entryFor(ILaunchConfiguration configuration) {
		try {
			for (ILaunchDescriptor descriptor : manager.getLaunchDescriptors()) {
				if (configuration.equals(descriptor.getAdapter(ILaunchConfiguration.class))) {
					return descriptor;
				}
			}
		} catch (CoreException e) {
			throw new IllegalStateException(e);
		}
		return null;
	}

	private static void activate(ILaunchDescriptor entry) throws CoreException {
		manager.setActiveLaunchDescriptor(entry);
		waitForActive(entry);
	}

	private void setLinking(boolean on) {
		UIThreadRunnable.syncExec(() -> store.setValue(Activator.PREF_LINK_WITH_SELECTION, on));
	}

	/** Sets the preference in the UI thread, as the preference page does. */
	private void setLaunchBarEnabled(boolean enabled) {
		UIThreadRunnable.syncExec(() -> store.setValue(Activator.PREF_ENABLE_LAUNCHBAR, enabled));
	}

	private static SWTBotTree projectExplorerTree() {
		SWTBotView view = bot.viewById(IPageLayout.ID_PROJECT_EXPLORER);
		view.show();
		return view.bot().tree();
	}

	/** Returns the Project Explorer item at the path, expanding its parents. */
	private static SWTBotTreeItem node(String... path) {
		SWTBotTreeItem item = projectExplorerTree().getTreeItem(path[0]);
		for (int i = 1; i < path.length; i++) {
			item = item.expand().getNode(path[i]);
		}
		return item;
	}

	private static void select(String... path) {
		node(path).select();
	}

	private static void waitForActive(ILaunchDescriptor entry) {
		waitFor(() -> entry.equals(activeEntry()), "Launch Bar entry should be " + entry.getName()); //$NON-NLS-1$
	}

	/**
	 * Checks that the active entry is still the given one once the selection has
	 * had time to reach the linker.
	 */
	private static void assertActiveStays(ILaunchDescriptor entry) {
		bot.sleep(QUIET_PERIOD_MS);
		ILaunchDescriptor active = activeEntry();
		assertEquals(entry, active, "Launch Bar entry should still be " + entry.getName() + " but is " //$NON-NLS-1$ //$NON-NLS-2$
				+ (active == null ? null : active.getName()));
	}

	private static ILaunchDescriptor activeEntry() {
		try {
			return manager.getActiveLaunchDescriptor();
		} catch (CoreException e) {
			throw new IllegalStateException(e);
		}
	}

	private static void waitFor(BooleanSupplier condition, String message) {
		bot.waitUntil(new DefaultCondition() {
			@Override
			public boolean test() {
				return condition.getAsBoolean();
			}

			@Override
			public String getFailureMessage() {
				return message;
			}
		});
	}
}
