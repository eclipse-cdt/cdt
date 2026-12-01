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

import java.lang.reflect.Array;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.cdt.cmake.core.CMakeBuildConfiguration;
import org.eclipse.cdt.cmake.core.CMakeNature;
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
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchConfigurationType;
import org.eclipse.debug.core.ILaunchConfigurationWorkingCopy;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.launchbar.core.target.ILaunchTarget;
import org.eclipse.launchbar.core.target.ILaunchTargetManager;
import org.eclipse.launchbar.core.target.ILaunchTargetWorkingCopy;
import org.eclipse.launchbar.ui.ILaunchBarLaunchConfigDialog;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Control;
import org.eclipse.swt.widgets.Display;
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

	private IProject project;
	private ILaunchTargetManager targetManager;
	private ILaunchTarget target;
	private ILaunchConfiguration launchConfig;
	private ILaunchConfigurationWorkingCopy wc;
	private IToolChainManager toolChainManager;
	private IToolChain testToolChain;
	private ICBuildConfigurationManager bcManager;

	private Shell shell;
	private CoreBuildTab tab;

	@BeforeEach
	public void setUp() throws Exception {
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
		testToolChain = createToolChain();
		toolChainManager.addToolChain(testToolChain);

	}

	@AfterEach
	public void tearDown() throws Throwable {
		runOnUiThread(() -> {
			if (shell != null) {
				shell.dispose();
			}
		});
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
	private static IToolChain createToolChain() {
		return (IToolChain) Proxy.newProxyInstance(CMakeBuildTabPendingEditsTest.class.getClassLoader(),
				new Class<?>[] { IToolChain.class }, (proxy, method, args) -> {
					switch (method.getName()) {
					case "getId":
						return TOOLCHAIN_ID;
					case "getTypeId":
						return TOOLCHAIN_TYPE;
					case "getName":
					case "toString":
						return "Test toolchain";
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
