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
package org.eclipse.cdt.cmake.ui.internal.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.cdt.cmake.core.CMakeBuildConfiguration;
import org.eclipse.cdt.cmake.core.CMakeNature;
import org.eclipse.cdt.cmake.core.internal.CMakeUtils;
import org.eclipse.cdt.core.build.ICBuildConfiguration;
import org.eclipse.cdt.core.build.ICBuildConfigurationManager;
import org.eclipse.cdt.core.build.IToolChain;
import org.eclipse.cdt.core.build.IToolChainManager;
import org.eclipse.cdt.launch.ui.corebuild.CoreBuildTab;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationType;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.jface.dialogs.IDialogConstants;
import org.eclipse.launchbar.core.target.ILaunchTarget;
import org.eclipse.launchbar.core.target.ILaunchTargetManager;
import org.eclipse.launchbar.core.target.ILaunchTargetWorkingCopy;
import org.eclipse.launchbar.ui.ILaunchBarLaunchConfigDialog;
import org.eclipse.swt.SWT;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
import org.eclipse.swt.widgets.Event;
import org.eclipse.swt.widgets.Shell;
import org.eclipse.swt.widgets.Text;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;
import org.osgi.framework.Bundle;
import org.osgi.framework.BundleContext;
import org.osgi.framework.FrameworkUtil;

/**
 * Tests that edits in the Build tab of a CMake launch configuration stay drafts until OK is pressed.
 * <p>
 * Also tests the CMake automatic configure prompt shown when OK changes the CMake settings.
 * <p>
 * The tab is exercised through {@link CoreBuildTab}, as the launch bar does.
 */
public class CMakeBuildTabPendingEditsTest {

	private static final String PROJECT_NAME = "CMakeBuildTabPendingEditsTest";
	private static final String TARGET_TYPE = "org.eclipse.cdt.cmake.ui.tests.targetType";
	private static final String TARGET_ID = "CMakeBuildTabPendingEditsTarget";
	private static final String LAUNCH_CONFIG_TYPE = "org.eclipse.cdt.launch.applicationLaunchType";
	private static final String TARGET_OS = "no-such-os";
	private static final String TARGET_ARCH = "no-such-arch";
	private static final String TOOLCHAIN_TYPE = "org.eclipse.cdt.cmake.ui.tests.toolChainType";
	private static final String TOOLCHAIN_ID = "org.eclipse.cdt.cmake.ui.tests.toolChain";
	private static final String OTHER_TOOLCHAIN_ID = "org.eclipse.cdt.cmake.ui.tests.otherToolChain";
	private static final String PROMPT_TITLE = "CMake settings changed";

	private IProject project;
	private ILaunchTargetManager targetManager;
	private ILaunchTarget target;
	private ILaunchConfiguration launchConfig;
	private ILaunchConfigurationWorkingCopy wc;
	private IToolChainManager toolChainManager;
	private IToolChain testToolChain;
	private IToolChain otherToolChain;
	private ICBuildConfigurationManager bcManager;

	private Shell shell;
	private CoreBuildTab tab;

	@BeforeEach
	public void setUp() throws Exception {
		// The preference persists in the test workspace
		CMakeUtils.setAutoConfigureEnabled(true);
		project = ResourcesPlugin.getWorkspace().getRoot().getProject(PROJECT_NAME);
		project.create(null);
		project.open(null);
		IProjectDescription description = project.getDescription();
		description.setNatureIds(new String[] { CMakeNature.ID });
		project.setDescription(description, null);

		// This test bundle is never started, so it has no BundleContext; use the bundle that provides the service
		Bundle launchBarCore = FrameworkUtil.getBundle(ILaunchTargetManager.class);
		launchBarCore.start();
		BundleContext context = launchBarCore.getBundleContext();
		targetManager = context.getService(context.getServiceReference(ILaunchTargetManager.class));
		ILaunchTargetWorkingCopy targetCopy = targetManager.addLaunchTarget(TARGET_TYPE, TARGET_ID).getWorkingCopy();
		targetCopy.setAttribute(ILaunchTarget.ATTR_OS, TARGET_OS);
		targetCopy.setAttribute(ILaunchTarget.ATTR_ARCH, TARGET_ARCH);
		target = targetCopy.save();

		ILaunchConfigurationType type = DebugPlugin.getDefault().getLaunchManager()
				.getLaunchConfigurationType(LAUNCH_CONFIG_TYPE);
		ILaunchConfigurationWorkingCopy workingCopy = type.newInstance(null, PROJECT_NAME);
		workingCopy.setMappedResources(new IResource[] { project });
		launchConfig = workingCopy.doSave();
		wc = launchConfig.getWorkingCopy();

		// A toolchain that matches the launch target
		Bundle cdtCore = FrameworkUtil.getBundle(IToolChainManager.class);
		cdtCore.start();
		context = cdtCore.getBundleContext();
		toolChainManager = context.getService(context.getServiceReference(IToolChainManager.class));
		// init toolChainManager via getAllToolChains()
		toolChainManager.getAllToolChains();
		bcManager = context.getService(context.getServiceReference(ICBuildConfigurationManager.class));
		testToolChain = createToolChain(TOOLCHAIN_ID, "Test toolchain");
		toolChainManager.addToolChain(testToolChain);

	}

	@AfterEach
	public void tearDown() throws Throwable {
		CMakeUtils.setAutoConfigureEnabled(true);
		runOnUiThread(() -> {
			if (shell != null) {
				shell.dispose();
			}
		});
		waitForCMakeJobs();
		if (launchConfig != null) {
			launchConfig.delete();
		}
		if (target != null) {
			targetManager.removeLaunchTarget(target);
		}
		if (project != null) {
			project.delete(true, true, null);
		}
		if (testToolChain != null) {
			toolChainManager.removeToolChain(testToolChain);
		}
		if (otherToolChain != null) {
			toolChainManager.removeToolChain(otherToolChain);
		}
	}

	/**
	 * This test verifies editing fields in the Build settings tab are saved to the build configuration
	 * only when OK is pressed (the tab is applied), not when the field is edited.
	 */
	@Test
	public void editsAreWrittenOnlyOnOkPressed() throws Throwable {
		runOnUiThread(() -> {
			createAndInitializeTab();
			ICBuildConfiguration buildConfig = getBuildConfiguration();
			String before = buildConfig.getProperty(CMakeBuildConfiguration.CMAKE_ARGUMENTS);
			Text cmakeArgs = findControls(shell, Text.class).get(0);
			String edited = cmakeArgs.getText() + " -DEDITED=1";
			cmakeArgs.setText(edited);
			assertEquals(before, buildConfig.getProperty(CMakeBuildConfiguration.CMAKE_ARGUMENTS),
					"Draft build settings are saved right after edited");
			// Simulate OK pressed
			tab.performApply(wc);
			assertEquals(edited.trim(), buildConfig.getProperty(CMakeBuildConfiguration.CMAKE_ARGUMENTS),
					"Build settings are NOT saved after OK pressed");
		});
	}

	/**
	 * This test verifies that switching back to the Build tab does not reload it,
	 * and all edited fields are remain
	 */
	@Test
	public void editsAreKeptWhenTheTabIsActivated() throws Throwable {
		runOnUiThread(() -> {
			createAndInitializeTab();
			Text cmakeArgs = findControls(shell, Text.class).get(0);
			String edited = cmakeArgs.getText() + " -DEDITED=1";
			cmakeArgs.setText(edited);
			tab.activated(wc);
			assertEquals(edited, cmakeArgs.getText(), "Build settings are re-initialized after activating build tab");
		});
	}

	/**
	 * This test verifies that when leaving the Build tab, it must not save the edits to the build configuration.
	 */
	@Test
	public void editsAreNotSavedWhenTheTabIsDeactivated() throws Throwable {
		runOnUiThread(() -> {
			createAndInitializeTab();
			ICBuildConfiguration buildConfig = getBuildConfiguration();
			String before = buildConfig.getProperty(CMakeBuildConfiguration.CMAKE_ARGUMENTS);
			Text cmakeArgs = findControls(shell, Text.class).get(0);
			cmakeArgs.setText(cmakeArgs.getText() + " -DEDITED=1");
			tab.deactivated(wc);
			assertEquals(before, buildConfig.getProperty(CMakeBuildConfiguration.CMAKE_ARGUMENTS),
					"Draft build settings are saved after deactivating build tab");
		});
	}

	/**
	 * This test verifies that applying the tab (as OK does) after changing the CMake settings asks whether to reconfigure CMake.
	 */
	@Test
	public void cmakeSettingsChangePrompts() throws Throwable {
		runOnUiThread(() -> {
			createAndInitializeTab();
			Button useDefaults = findControls(shell, Button.class).get(0);
			useDefaults.setSelection(false);
			useDefaults.notifyListeners(SWT.Selection, new Event());
			Text cmakeArgs = findControls(shell, Text.class).get(0);
			cmakeArgs.setText(cmakeArgs.getText() + " -DEDITED=1");
			assertTrue(applyAndAnswerPrompt(IDialogConstants.NO_LABEL), "No prompt after CMake settings changed");
		});
	}

	/**
	 * This test verifies that answering Yes to the prompt configures CMake from scratch.
	 */
	@Test
	public void promptYesReconfiguresFromScratch() throws Throwable {
		runOnUiThread(() -> {
			Path stale = switchToolchain();
			assertTrue(applyAndAnswerPrompt(IDialogConstants.YES_LABEL), "No prompt after toolchain changed");
			waitForCMakeJobs();
			assertFalse(Files.exists(stale), "CMakeFiles is not deleted after Yes is answered");
		});
	}

	/**
	 * This test verifies that answering No to the prompt leaves the CMake build files alone.
	 */
	@Test
	public void promptNoKeepsCMakeFiles() throws Throwable {
		runOnUiThread(() -> {
			Path stale = switchToolchain();
			assertTrue(applyAndAnswerPrompt(IDialogConstants.NO_LABEL), "No prompt after toolchain changed");
			waitForCMakeJobs();
			assertTrue(Files.exists(stale), "CMakeFiles is deleted after No is answered");
		});
	}

	/**
	 * This test verifies that applying the tab (as OK does) without changing anything does not prompt.
	 */
	@Test
	public void noPromptWhenNothingChanged() throws Throwable {
		runOnUiThread(() -> {
			createAndInitializeTab();
			assertFalse(applyAndAnswerPrompt(IDialogConstants.NO_LABEL), "Prompt shown although nothing changed");
		});
	}

	/**
	 * This test verifies that nothing prompts when CMake automatic configure is disabled in the preferences.
	 */
	@Test
	public void noPromptWhenAutoConfigureDisabled() throws Throwable {
		CMakeUtils.setAutoConfigureEnabled(false);
		runOnUiThread(() -> {
			switchToolchain();
			assertFalse(applyAndAnswerPrompt(IDialogConstants.NO_LABEL),
					"Prompt shown although automatic configure is disabled");
		});
	}

	/**
	 * Opens the tab and selects the second toolchain, which changes the build configuration. Must be called on the UI
	 * thread.
	 *
	 * @return a stale file in the CMakeFiles folder of the selected build configuration
	 */
	private Path switchToolchain() throws Exception {
		otherToolChain = createToolChain(OTHER_TOOLCHAIN_ID, "Other toolchain");
		toolChainManager.addToolChain(otherToolChain);
		// Without it, nothing is configured
		project.getFile("CMakeLists.txt").create(new byte[0], true, false, null);
		createAndInitializeTab();
		Combo toolchains = findControls(shell, Combo.class).get(0);
		// Item 0 is the default toolchain, which is the same as item 1
		toolchains.select(2);
		toolchains.notifyListeners(SWT.Selection, new Event());
		IToolChain selected = otherToolChain.getName().equals(toolchains.getItem(2)) ? otherToolChain : testToolChain;
		CMakeBuildConfiguration config = (CMakeBuildConfiguration) bcManager.getBuildConfiguration(project, selected,
				ILaunchManager.RUN_MODE, target, new NullProgressMonitor());
		Path stale = config.getBuildDirectory().resolve("CMakeFiles").resolve("stale.txt");
		Files.createDirectories(stale.getParent());
		Files.createFile(stale);
		return stale;
	}

	/**
	 * Applies the tab (as OK does), then presses the button labelled {@code answer} on the CMake configure prompt if it opens. Must be
	 * called on the UI thread.
	 *
	 * @return whether the prompt opened
	 */
	private boolean applyAndAnswerPrompt(String answer) {
		Display display = Display.getCurrent();
		AtomicBoolean prompted = new AtomicBoolean();
		tab.performApply(wc);
		// Queued after the runnable that opens the prompt, so it runs inside the prompt's event loop
		display.asyncExec(() -> {
			for (Shell s : display.getShells()) {
				if (PROMPT_TITLE.equals(s.getText())) {
					prompted.set(true);
					// Never throw here: the prompt would stay open and block the test
					findControls(s, Button.class).stream().filter(b -> answer.equals(b.getText())).findFirst()
							.ifPresentOrElse(b -> b.notifyListeners(SWT.Selection, new Event()), s::close);
				}
			}
		});
		while (display.readAndDispatch()) {
			// run the queued runnables
		}
		return prompted.get();
	}

	/**
	 * Waits for the CMake configure jobs, running the UI events meanwhile when called on the UI thread.
	 */
	private static void waitForCMakeJobs() throws InterruptedException {
		Display display = Display.getCurrent();
		long end = System.currentTimeMillis() + 60_000;
		while (Job.getJobManager().find(CMakeBuildConfiguration.class).length > 0) {
			assertTrue(System.currentTimeMillis() < end, "CMake configure jobs still running");
			if (display == null || !display.readAndDispatch()) {
				Thread.sleep(50);
			}
		}
	}

	private ICBuildConfiguration getBuildConfiguration() throws CoreException {
		return bcManager.getBuildConfiguration(project, testToolChain, ILaunchManager.RUN_MODE, target,
				new NullProgressMonitor());
	}

	/**
	 * Creates the tab the same way the launch bar dialog does. Must be called on the UI thread.
	 */
	private void createAndInitializeTab() {
		shell = new Shell(Display.getDefault());
		tab = new CoreBuildTab();
		tab.setLaunchConfigurationDialog(createDialog());
		tab.createControl(shell);
		tab.initializeFrom(launchConfig);
	}

	private ILaunchBarLaunchConfigDialog createDialog() {
		return (ILaunchBarLaunchConfigDialog) Proxy.newProxyInstance(getClass().getClassLoader(),
				new Class<?>[] { ILaunchBarLaunchConfigDialog.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "getLaunchTarget":
						return target;
					case "getMode":
						return ILaunchManager.RUN_MODE;
					case "updateButtons":
						// The real dialog applies the tab on every edit, and so does this stub.
						// This is what makes editsAreWrittenOnlyOnOkPressed catch a regression: if a tab
						// saved drafts in performApply, the edit would reach the build configuration early.
						tab.performApply(wc);
						return null;
					default:
						Class<?> returnType = method.getReturnType();
						return returnType.isPrimitive() && returnType != void.class
								? Array.get(Array.newInstance(returnType, 1), 0)
								: null;
					}
				});
	}

	/**
	 * Creates a toolchain that matches the launch target. Only the properties used to match a toolchain to a launch
	 * target and to identify it are implemented.
	 */
	private static IToolChain createToolChain(String id, String name) {
		return (IToolChain) Proxy.newProxyInstance(CMakeBuildTabPendingEditsTest.class.getClassLoader(),
				new Class<?>[] { IToolChain.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "getId":
						return id;
					case "getTypeId":
						return TOOLCHAIN_TYPE;
					case "getName":
					case "toString":
						return name;
					case "getVersion":
						return "1";
					case "getProperty":
						if (IToolChain.ATTR_OS.equals(args[0])) {
							return TARGET_OS;
						}
						return IToolChain.ATTR_ARCH.equals(args[0]) ? TARGET_ARCH : null;
					case "hashCode":
						return System.identityHashCode(proxy);
					case "equals":
						return proxy == args[0];
					default:
						if (method.isDefault()) {
							return InvocationHandler.invokeDefault(proxy, method, args);
						}
						Class<?> returnType = method.getReturnType();
						if (returnType.isPrimitive() && returnType != void.class) {
							return Array.get(Array.newInstance(returnType, 1), 0);
						}
						if (returnType.isArray()) {
							return Array.newInstance(returnType.getComponentType(), 0);
						}
						return returnType == List.class ? List.of() : null;
					}
				});
	}

	private static <T extends Control> List<T> findControls(Composite parent, Class<T> type) {
		List<T> result = new ArrayList<>();
		for (Control child : parent.getChildren()) {
			if (type.isInstance(child)) {
				result.add(type.cast(child));
			}
			if (child instanceof Composite) {
				result.addAll(findControls((Composite) child, type));
			}
		}
		return result;
	}

	private static void runOnUiThread(Executable executable) throws Throwable {
		AtomicReference<Throwable> failure = new AtomicReference<>();
		Display.getDefault().syncExec(() -> {
			try {
				executable.execute();
			} catch (Throwable t) {
				failure.set(t);
			}
		});
		if (failure.get() != null) {
			throw failure.get();
		}
	}
}
