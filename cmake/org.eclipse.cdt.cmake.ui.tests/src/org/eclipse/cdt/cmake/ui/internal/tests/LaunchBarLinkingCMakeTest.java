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
package org.eclipse.cdt.cmake.ui.internal.tests;

import static org.eclipse.swtbot.eclipse.finder.matchers.WidgetMatcherFactory.withPartName;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.allOf;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.widgetOfType;
import static org.eclipse.swtbot.swt.finder.matchers.WidgetMatcherFactory.withText;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.concurrent.TimeUnit;
import java.util.function.BooleanSupplier;

import org.eclipse.cdt.cmake.core.CMakeNature;
import org.eclipse.cdt.core.CCProjectNature;
import org.eclipse.cdt.core.CCorePlugin;
import org.eclipse.cdt.core.CProjectNature;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.IWorkspace;
import org.eclipse.core.resources.IWorkspaceDescription;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.preferences.IEclipsePreferences;
import org.eclipse.core.runtime.preferences.InstanceScope;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationType;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.debug.core.ILaunchMode;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.ILaunchDescriptor;
import org.eclipse.launchbar.core.target.ILaunchTarget;
import org.eclipse.launchbar.core.target.ILaunchTargetManager;
import org.eclipse.swt.widgets.Label;
import org.eclipse.swtbot.eclipse.finder.SWTWorkbenchBot;
import org.eclipse.swtbot.eclipse.finder.widgets.SWTBotView;
import org.eclipse.swtbot.swt.finder.finders.UIThreadRunnable;
import org.eclipse.swtbot.swt.finder.utils.SWTBotPreferences;
import org.eclipse.swtbot.swt.finder.waits.DefaultCondition;
import org.eclipse.swtbot.swt.finder.widgets.SWTBotTreeItem;
import org.eclipse.ui.IEditorPart;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IWorkbenchPage;
import org.eclipse.ui.PartInitException;
import org.eclipse.ui.PlatformUI;
import org.eclipse.ui.ide.IDE;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;

/**
 * SWTBot tests (run with JUnit 5) for linking the Launch Bar with the workbench
 * selection, with real CDT projects, views, editors, Launch Targets and launch
 * modes. They select projects in the real Project Explorer and C/C++ Projects
 * view, activate real C editors and select in the Outline view, and check the
 * Launch Bar entry, target and mode that follow.
 * <p>
 * Each Launch Bar entry remembers its own target and mode. Most of these tests
 * check that linking reaches that existing per-entry restore correctly, because
 * linking makes switching entries much more frequent.
 * <p>
 * The projects are created with their natures rather than with the New Project
 * wizard, and are never built, so no toolchain is needed: CMake and Core Build
 * Makefile projects support the Local target and every Generic Target. A
 * Generic Target supports the Run mode only.
 * <p>
 * After every test, no launch configuration may have been created or deleted,
 * nothing may have been launched, and the CMake projects must not have been
 * built or configured.
 * <p>
 * The IDs in the test comments, such as S1 or T2, are those of the test matrix
 * in <a href="https://github.com/eclipse-cdt/cdt/issues/1590">issue #1590</a>.
 */
@Timeout(value = 3, unit = TimeUnit.MINUTES)
public class LaunchBarLinkingCMakeTest {

	/** {@code Activator.PREF_LINK_WITH_SELECTION} of the Launch Bar controls. */
	private static final String LINK_PREFERENCE = "linkWithSelection";
	private static final String LAUNCH_BAR_CONTROLS = "org.eclipse.launchbar.ui.controls";
	private static final String MAKE_NATURE = "org.eclipse.cdt.make.core.makeNature";
	private static final String GENERIC_TARGET_TYPE = "org.eclipse.cdt.launchTargetType.generic";
	private static final String APPLICATION_LAUNCH_TYPE = "org.eclipse.cdt.launch.applicationLaunchType";
	private static final String C_PROJECTS_VIEW = "org.eclipse.cdt.ui.CView";
	private static final String INCLUDES = "Includes";
	private static final String SOURCE = "int main(void) {\n\treturn 0;\n}\n";
	/** The label in front of the Launch Bar target selector. */
	private static final String TARGET_SELECTOR_LABEL = "on:";

	private static SWTWorkbenchBot bot;
	private static ILaunchBarManager manager;
	private static ILaunchTargetManager targetManager;

	private boolean autoBuilding;
	private final List<IProject> projects = new ArrayList<>();
	private final List<ILaunchTarget> targets = new ArrayList<>();
	private final List<ILaunchConfiguration> configurations = new ArrayList<>();
	private int configurationCount;
	private int launchCount;

	/**
	 * Each entry remembers its target and mode in the workspace preferences, by
	 * project name. Unique project names give every test entries that remember
	 * nothing yet.
	 */
	private String suffix;
	private IProject cmakeA;
	private IProject cmakeB;
	private IProject makeC;
	private ILaunchDescriptor entryA;
	private ILaunchDescriptor entryB;
	private ILaunchDescriptor entryC;
	private ILaunchTarget local;

	@BeforeAll
	public static void beforeClass() {
		SWTBotPreferences.KEYBOARD_LAYOUT = "EN_US";
		SWTBotPreferences.TIMEOUT = 10000;
		bot = new SWTWorkbenchBot();
		// This test bundle is never started, so it has no BundleContext; use the bundle that provides the services
		Bundle launchBarCore = FrameworkUtil.getBundle(ILaunchBarManager.class);
		BundleContext context = launchBarCore.getBundleContext();
		manager = context.getService(context.getServiceReference(ILaunchBarManager.class));
		targetManager = context.getService(context.getServiceReference(ILaunchTargetManager.class));
	}

	@BeforeEach
	public void before() throws CoreException {
		bot.resetWorkbench();
		for (SWTBotView view : bot.views(withPartName("Welcome"))) {
			view.close();
		}
		bot.perspectiveById("org.eclipse.cdt.ui.CPerspective").activate();
		bot.shell().activate();

		// Building is not part of these tests; make sure nothing builds the projects
		IWorkspace workspace = ResourcesPlugin.getWorkspace();
		IWorkspaceDescription description = workspace.getDescription();
		autoBuilding = description.isAutoBuilding();
		description.setAutoBuilding(false);
		workspace.setDescription(description);

		suffix = Long.toString(System.nanoTime(), 36);
		local = targetManager.getLocalLaunchTarget();
		cmakeA = createProject("cmakeA", "CMakeLists.txt", CMakeNature.ID);
		cmakeB = createProject("cmakeB", "CMakeLists.txt", CMakeNature.ID);
		makeC = createProject("makeC", "Makefile", MAKE_NATURE);
		entryA = entryFor(cmakeA);
		entryB = entryFor(cmakeB);
		entryC = entryFor(makeC);
		activate(entryA);
		waitFor(() -> local.equals(activeTarget()), "the Local target should be active");

		ILaunchManager launchManager = DebugPlugin.getDefault().getLaunchManager();
		configurationCount = launchManager.getLaunchConfigurations().length;
		launchCount = launchManager.getLaunches().length;
		setLinking(true);
	}

	@AfterEach
	public void after() throws CoreException {
		setLinking(false);
		try {
			ILaunchManager launchManager = DebugPlugin.getDefault().getLaunchManager();
			assertEquals(configurationCount + configurations.size(), launchManager.getLaunchConfigurations().length,
					"linking must not create or delete launch configurations");
			assertEquals(launchCount, launchManager.getLaunches().length, "linking must not launch anything");
			assertFalse(cmakeA.getFolder("build").exists() || cmakeB.getFolder("build").exists(),
					"linking must not build or configure the projects");
		} finally {
			for (ILaunchConfiguration configuration : configurations) {
				configuration.delete();
			}
			// Switch to an entry that stays, so that removing the targets below does not change a test entry
			activate(entryA);
			setTarget(local);
			for (ILaunchTarget target : targets) {
				targetManager.removeLaunchTarget(target);
			}
			CCorePlugin.getIndexManager().joinIndexer(10000, new NullProgressMonitor());
			for (IProject project : projects) {
				project.delete(true, true, null);
			}
			IWorkspace workspace = ResourcesPlugin.getWorkspace();
			IWorkspaceDescription description = workspace.getDescription();
			description.setAutoBuilding(autoBuilding);
			workspace.setDescription(description);
		}
	}

	/**
	 * P1, P2, S1: selecting a CMake or Core Build Makefile project, or a file in
	 * one, switches to that project's entry.
	 */
	@Test
	public void selectingCoreBuildProjectsSwitchesEntry() throws CoreException {
		select(makeC.getName());
		waitForActive(entryC);
		select(cmakeB.getName(), "CMakeLists.txt");
		waitForActive(entryB);
		select(cmakeA.getName());
		waitForActive(entryA);
	}

	/**
	 * T1: with only the Local target in use, Local stays selected while switching
	 * between entries.
	 */
	@Test
	public void localTargetStaysSelected() throws CoreException {
		selectAndExpect(cmakeB, entryB, local, null);
		selectAndExpect(makeC, entryC, local, null);
		selectAndExpect(cmakeA, entryA, local, null);
	}

	/**
	 * T2: an entry that remembers Local and one that remembers a Generic Target
	 * each get their own target back.
	 */
	@Test
	public void entriesRestoreLocalAndGenericTargets() throws CoreException {
		ILaunchTarget generic1 = createGenericTarget("generic1");
		setTarget(local);
		activate(entryB);
		setTarget(generic1);

		selectAndExpect(cmakeA, entryA, local, null);
		selectAndExpect(cmakeB, entryB, generic1, null);
		selectAndExpect(cmakeA, entryA, local, null);
	}

	/**
	 * T3: two entries that remember different Generic Targets each get their own
	 * target back.
	 */
	@Test
	public void entriesRestoreTwoGenericTargets() throws CoreException {
		ILaunchTarget generic1 = createGenericTarget("generic1");
		ILaunchTarget generic2 = createGenericTarget("generic2");
		setTarget(generic1);
		activate(entryB);
		setTarget(generic2);

		selectAndExpect(cmakeA, entryA, generic1, null);
		selectAndExpect(cmakeB, entryB, generic2, null);
		selectAndExpect(cmakeA, entryA, generic1, null);
	}

	/**
	 * T4: an entry that has never had a target chosen keeps the current target,
	 * because it supports it.
	 */
	@Test
	public void entryWithoutRememberedTargetKeepsCurrentTarget() throws CoreException {
		ILaunchTarget generic1 = createGenericTarget("generic1");
		ILaunchTarget generic2 = createGenericTarget("generic2");
		setTarget(generic1);
		selectAndExpect(cmakeB, entryB, generic1, null);

		selectAndExpect(cmakeA, entryA, generic1, null);
		setTarget(generic2);
		selectAndExpect(cmakeB, entryB, generic2, null);
	}

	/**
	 * T5: an entry whose remembered target was deleted gets the target the Launch
	 * Bar lists last for it, normally the most recently added one.
	 */
	@Test
	public void entryWithDeletedTargetGetsLastTarget() throws CoreException {
		ILaunchTarget generic1 = createGenericTarget("generic1");
		createGenericTarget("generic2");
		activate(entryB);
		setTarget(generic1);
		activate(entryA);
		setTarget(local);
		targetManager.removeLaunchTarget(generic1);
		targets.remove(generic1);

		select(cmakeB.getName());
		waitForActive(entryB);
		ILaunchTarget[] supported = manager.getLaunchTargets(entryB);
		ILaunchTarget expected = supported[supported.length - 1];
		waitFor(() -> expected.equals(activeTarget()), "the target should be " + expected.getId());
		assertNotEquals(generic1, activeTarget());
	}

	/**
	 * T6: the target selector is hidden for an entry whose type does not support
	 * targets, such as a C/C++ Application launch configuration. Switching to
	 * such an entry and back restores the target and shows the selector again.
	 */
	@Test
	public void targetIsRestoredAfterEntryWithoutTargets() throws CoreException {
		ILaunchTarget generic1 = createGenericTarget("generic1");
		setTarget(generic1);
		IProject plainD = createProject("plainD", null);
		ILaunchConfigurationType type = DebugPlugin.getDefault().getLaunchManager()
				.getLaunchConfigurationType(APPLICATION_LAUNCH_TYPE);
		ILaunchConfigurationWorkingCopy wc = type.newInstance(null, plainD.getName());
		wc.setMappedResources(new IResource[] { plainD });
		configurations.add(wc.doSave());
		activate(entryA);

		select(plainD.getName());
		waitFor(() -> plainD.getName().equals(activeEntryName()), "the entry should be " + plainD.getName());
		waitFor(() -> !targetSelectorShown(), "the target selector should be hidden");

		selectAndExpect(cmakeA, entryA, generic1, null);
		waitFor(LaunchBarLinkingCMakeTest::targetSelectorShown, "the target selector should be shown");
	}

	/**
	 * M1: an entry that remembers Run and one that remembers Debug each get their
	 * own mode back.
	 */
	@Test
	public void entriesRestoreTheirModes() throws CoreException {
		setMode("run");
		activate(entryB);
		setMode("debug");

		selectAndExpect(cmakeA, entryA, local, "run");
		selectAndExpect(cmakeB, entryB, local, "debug");
		selectAndExpect(cmakeA, entryA, local, "run");
	}

	/**
	 * M2: an entry that has never had a mode chosen keeps the current mode, while
	 * it supports it.
	 */
	@Test
	public void entryWithoutRememberedModeKeepsCurrentMode() throws CoreException {
		setMode("debug");
		selectAndExpect(cmakeB, entryB, local, "debug");

		selectAndExpect(cmakeA, entryA, local, "debug");
		setMode("run");
		selectAndExpect(cmakeB, entryB, local, "run");
	}

	/**
	 * M3: switching from an entry in Debug mode to an entry on a Generic Target,
	 * which supports Run only, gives Run; switching back gives Debug again.
	 */
	@Test
	public void modeFallsBackToRunOnGenericTarget() throws CoreException {
		ILaunchTarget generic1 = createGenericTarget("generic1");
		setTarget(local);
		activate(entryB);
		setTarget(generic1);
		activate(entryA);
		setMode("debug");

		selectAndExpect(cmakeB, entryB, generic1, "run");
		selectAndExpect(cmakeA, entryA, local, "debug");
	}

	/**
	 * Selecting a project, or a file in it, in the C/C++ Projects view switches to
	 * that project's entry.
	 */
	@Test
	public void selectingInCProjectsViewSwitchesEntry() throws CoreException {
		SWTBotView view = showView(C_PROJECTS_VIEW);
		selectIn(view, cmakeB.getName());
		waitForActive(entryB);
		selectIn(view, makeC.getName(), "Makefile");
		waitForActive(entryC);
	}

	/**
	 * Selecting a project's Includes node, or an include folder under it, in the
	 * C/C++ Projects view switches to that project's entry. The node is only
	 * shown if the project has include paths, which needs a toolchain, so the test
	 * is skipped without one.
	 */
	@Test
	public void selectingIncludesInCProjectsViewSwitchesEntry() throws CoreException {
		createSource(cmakeB);
		SWTBotView view = showView(C_PROJECTS_VIEW);
		SWTBotTreeItem project = view.bot().tree().getTreeItem(cmakeB.getName()).expand();
		Assumptions.assumeTrue(project.getNodes().contains(INCLUDES), "no Includes node without a toolchain");
		SWTBotTreeItem includes = project.getNode(INCLUDES);
		includes.select();
		waitForActive(entryB);
		activate(entryA);
		List<String> folders = includes.expand().getNodes();
		Assumptions.assumeFalse(folders.isEmpty(), "no include folders");
		includes.getNode(folders.get(0)).select();
		waitForActive(entryB);
	}

	/**
	 * Activating the C editor of a file switches to the entry of the file's
	 * project, as clicking its tab does.
	 */
	@Test
	public void activatingCEditorsOfTwoProjectsSwitchesEntry() throws CoreException {
		IEditorPart editorA = openEditor(createSource(cmakeA));
		IEditorPart editorB = openEditor(createSource(cmakeB));
		activateEditor(editorB);
		waitForActive(entryB);
		activateEditor(editorA);
		waitForActive(entryA);
	}

	/**
	 * Selecting a function in the Outline view switches to the entry of the
	 * function's project, even after another entry was chosen in the Launch Bar.
	 */
	@Test
	public void selectingInOutlineSwitchesEntry() throws CoreException {
		IEditorPart editorB = openEditor(createSource(cmakeB));
		activateEditor(editorB);
		waitForActive(entryB);
		activate(entryA);

		SWTBotView outline = showView(IPageLayout.ID_OUTLINE);
		SWTBotTreeItem[] main = new SWTBotTreeItem[1];
		waitFor(() -> {
			for (SWTBotTreeItem item : outline.bot().tree().getAllItems()) {
				if (item.getText().startsWith("main")) {
					main[0] = item;
					return true;
				}
			}
			return false;
		}, "no main function in the Outline view");
		main[0].select();
		waitForActive(entryB);
	}

	private static IFile createSource(IProject project) throws CoreException {
		IFile file = project.getFile("main.c");
		if (!file.exists()) {
			file.create(new ByteArrayInputStream(SOURCE.getBytes(StandardCharsets.UTF_8)), true, null);
		}
		return file;

	}

	private static IWorkbenchPage activePage() {
		return PlatformUI.getWorkbench().getActiveWorkbenchWindow().getActivePage();
	}

	private static SWTBotView showView(String id) {
		UIThreadRunnable.syncExec(() -> {
			try {
				activePage().showView(id);
			} catch (PartInitException e) {
				throw new IllegalStateException(e);
			}
		});
		SWTBotView view = bot.viewById(id);
		view.show();
		return view;
	}

	private static void selectIn(SWTBotView view, String... path) {
		view.show();
		SWTBotTreeItem item = view.bot().tree().getTreeItem(path[0]);
		for (int i = 1; i < path.length; i++) {
			item = item.expand().getNode(path[i]);
		}
		item.select();
	}

	/** Opens the file in its default editor, without activating it. */
	private static IEditorPart openEditor(IFile file) {
		IEditorPart[] editor = new IEditorPart[1];
		UIThreadRunnable.syncExec(() -> {
			try {
				editor[0] = IDE.openEditor(activePage(), file, false);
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

	/**
	 * Creates an open project with the C and C++ natures and the given nature, and
	 * a build file, unless the nature is {@code null}.
	 */
	private IProject createProject(String name, String buildFile, String nature) throws CoreException {
		IProject project = ResourcesPlugin.getWorkspace().getRoot().getProject(name + "_" + suffix);
		project.create(null);
		project.open(null);
		projects.add(project);
		if (nature != null) {
			project.getFile(buildFile).create(new ByteArrayInputStream("\n".getBytes(StandardCharsets.UTF_8)), true,
					null);
			IProjectDescription description = project.getDescription();
			description.setNatureIds(new String[] { CProjectNature.C_NATURE_ID, CCProjectNature.CC_NATURE_ID, nature });
			project.setDescription(description, null);
		}
		return project;
	}

	private IProject createProject(String name, String nature) throws CoreException {
		return createProject(name, null, nature);
	}

	/**
	 * Creates a Generic Target. The Launch Bar makes a new target the active
	 * target, so the active entry remembers it. An entry only remembers a target
	 * when the target changes while the entry is active, so set the target of
	 * another entry to something else before switching to it.
	 */
	private ILaunchTarget createGenericTarget(String name) {
		ILaunchTarget target = targetManager.addLaunchTarget(GENERIC_TARGET_TYPE, name + "_" + suffix);
		targets.add(target);
		return target;
	}

	/** Returns the entry the Launch Bar makes for the project. */
	private static ILaunchDescriptor entryFor(IProject project) {
		ILaunchDescriptor[] entry = new ILaunchDescriptor[1];
		waitFor(() -> {
			try {
				for (ILaunchDescriptor descriptor : manager.getLaunchDescriptors()) {
					if (project.equals(descriptor.getAdapter(IProject.class))) {
						entry[0] = descriptor;
						return true;
					}
				}
			} catch (CoreException e) {
				throw new IllegalStateException(e);
			}
			return false;
		}, "no Launch Bar entry for " + project.getName());
		return entry[0];
	}

	private static void activate(ILaunchDescriptor entry) throws CoreException {
		manager.setActiveLaunchDescriptor(entry);
		waitForActive(entry);
	}

	private static void setTarget(ILaunchTarget target) throws CoreException {
		manager.setActiveLaunchTarget(target);
		waitFor(() -> target.equals(activeTarget()), "the target should be " + target.getId());
	}

	private static void setMode(String modeId) throws CoreException {
		manager.setActiveLaunchMode(DebugPlugin.getDefault().getLaunchManager().getLaunchMode(modeId));
		waitFor(() -> modeId.equals(activeModeId()), "the mode should be " + modeId);
	}

	/** Turns linking on or off through its preference, as the toolbar button does. */
	private static void setLinking(boolean on) {
		IEclipsePreferences preferences = InstanceScope.INSTANCE.getNode(LAUNCH_BAR_CONTROLS);
		if (on) {
			preferences.putBoolean(LINK_PREFERENCE, true);
		} else {
			preferences.remove(LINK_PREFERENCE);
		}
	}

	/**
	 * Selects the project in Project Explorer, then waits for its entry and, if
	 * given, the target and mode.
	 */
	private static void selectAndExpect(IProject project, ILaunchDescriptor entry, ILaunchTarget target,
			String modeId) {
		select(project.getName());
		waitForActive(entry);
		if (target != null) {
			waitFor(() -> target.equals(activeTarget()), "the target of " + entry.getName() + " should be "
					+ target.getId() + " but is " + describe(activeTarget()));
		}
		if (modeId != null) {
			waitFor(() -> modeId.equals(activeModeId()),
					"the mode of " + entry.getName() + " should be " + modeId + " but is " + activeModeId());
		}
	}

	private static void select(String... path) {
		SWTBotView view = bot.viewById("org.eclipse.ui.navigator.ProjectExplorer");
		view.show();
		SWTBotTreeItem item = view.bot().tree().getTreeItem(path[0]);
		for (int i = 1; i < path.length; i++) {
			item = item.expand().getNode(path[i]);
		}
		item.select();
	}

	private static boolean targetSelectorShown() {
		return !bot.getFinder().findControls(allOf(widgetOfType(Label.class), withText(TARGET_SELECTOR_LABEL)))
				.isEmpty();
	}

	private static void waitForActive(ILaunchDescriptor entry) {
		waitFor(() -> entry.equals(activeEntry()),
				"the entry should be " + entry.getName() + " but is " + activeEntryName());
	}

	private static ILaunchDescriptor activeEntry() {
		try {
			return manager.getActiveLaunchDescriptor();
		} catch (CoreException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String activeEntryName() {
		ILaunchDescriptor active = activeEntry();
		return active == null ? null : active.getName();
	}

	private static ILaunchTarget activeTarget() {
		try {
			return manager.getActiveLaunchTarget();
		} catch (CoreException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String activeModeId() {
		try {
			ILaunchMode mode = manager.getActiveLaunchMode();
			return mode == null ? null : mode.getIdentifier();
		} catch (CoreException e) {
			throw new IllegalStateException(e);
		}
	}

	private static String describe(ILaunchTarget target) {
		return target == null ? null : Objects.toString(target.getId());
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
