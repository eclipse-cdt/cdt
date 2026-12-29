/*******************************************************************************
 * Copyright (c) 2027 Renesas Electronics Europe and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.cdt.cmake.core.internal;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.eclipse.cdt.cmake.core.CMakeBuildConfiguration;
import org.eclipse.cdt.cmake.core.CMakeNature;
import org.eclipse.cdt.core.CCProjectNature;
import org.eclipse.cdt.core.CProjectNature;
import org.eclipse.cdt.core.build.ICBuildConfigurationManager;
import org.eclipse.cdt.core.build.IToolChain;
import org.eclipse.cdt.core.build.IToolChainManager;
import org.eclipse.cdt.core.testplugin.ResourceHelper;
import org.eclipse.cdt.core.testplugin.util.BaseTestCase5;
import org.eclipse.cdt.debug.core.launch.CoreBuildLaunchBarTracker;
import org.eclipse.cdt.debug.core.launch.GenericTargetTypeProvider;
import org.eclipse.core.resources.IBuildConfiguration;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.runtime.jobs.IJobChangeEvent;
import org.eclipse.core.runtime.jobs.IJobChangeListener;
import org.eclipse.core.runtime.jobs.ISchedulingRule;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.core.runtime.jobs.JobChangeAdapter;
import org.eclipse.debug.core.DebugPlugin;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.debug.core.ILaunchMode;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.ILaunchDescriptor;
import org.eclipse.launchbar.core.target.ILaunchTarget;
import org.eclipse.launchbar.core.target.ILaunchTargetManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests for {@link CMakeLaunchBarListener}.
 */
public class CMakeLaunchBarListenerTests extends BaseTestCase5 {
	private final ILaunchTargetManager launchTargetManager = Activator.getService(ILaunchTargetManager.class);
	private final IToolChainManager toolChainManager = Activator.getService(IToolChainManager.class);
	private final ILaunchBarManager launchBarManager = Activator.getService(ILaunchBarManager.class);
	private final ILaunchManager launchManager = DebugPlugin.getDefault().getLaunchManager();
	private final List<IToolChain> removedToolChains = new ArrayList<>();
	private IToolChain mockToolChain;
	private IProject project;
	private ILaunchTarget target;

	@BeforeEach
	public void setup() throws Exception {
		// Temporary disable for setup
		CMakeUtils.setAutoConfigureEnabled(false);
		// Only the mock toolchain, so the launch bar tracker picks it whatever is installed on the host
		removedToolChains.addAll(toolChainManager.getAllToolChains());
		for (IToolChain toolChain : removedToolChains) {
			toolChainManager.removeToolChain(toolChain);
		}
		mockToolChain = mock(IToolChain.class);
		when(mockToolChain.getTypeId()).thenReturn("tc_typeId");
		when(mockToolChain.getId()).thenReturn("tcId");
		when(mockToolChain.getBuildConfigNameFragment()).thenReturn("MockToolchain");
		when(mockToolChain.matches(anyMap())).thenReturn(true);
		toolChainManager.addToolChain(mockToolChain);
		project = createCMakeProject(getName());
		launchBarManager.setActiveLaunchDescriptor(descriptorOf(project));
		target = launchTargetManager.addLaunchTarget(GenericTargetTypeProvider.TYPE_ID, getName());
		launchBarManager.setActiveLaunchTarget(target);
		ILaunchMode mode = launchManager.getLaunchMode(ILaunchManager.RUN_MODE);
		launchBarManager.setActiveLaunchMode(mode);
		waitForLaunchBarTracker();
		// Re-enable for testing
		CMakeUtils.setAutoConfigureEnabled(true);
	}

	@AfterEach
	public void cleanup() throws Exception {
		waitForLaunchBarTracker();
		launchTargetManager.removeLaunchTarget(target);
		toolChainManager.removeToolChain(mockToolChain);
		for (IToolChain toolChain : removedToolChains) {
			toolChainManager.addToolChain(toolChain);
		}
	}

	/**
	 * Test that {@link CMakeLaunchBarListener}'s <code>configure()</code> configures the active build configuration
	 * only when it is the one the launch bar tracker picks for the mode and target.
	 */
	@Test
	public void configureOnlyPickedConfig() throws Exception {
		ILaunchTarget target = launchBarManager.getActiveLaunchTarget();
		String activeMode = launchBarManager.getActiveLaunchMode().getIdentifier();
		String otherMode = ILaunchManager.RUN_MODE.equals(activeMode) ? ILaunchManager.DEBUG_MODE
				: ILaunchManager.RUN_MODE;
		// Exists, but is not active
		Activator.getService(ICBuildConfigurationManager.class).getBuildConfiguration(project, mockToolChain, otherMode,
				target, null);
		IFile cmakeLists = project.getFile("CMakeLists.txt");
		cmakeLists.create(new byte[0], true, false, null);
		ISchedulingRule root = ResourcesPlugin.getWorkspace().getRoot();
		// Keeps the configure job waiting
		Job.getJobManager().beginRule(root, null);
		try {
			assertThat(configure(otherMode, target), is(nullValue()));
			assertThat(configure(activeMode, target), is(notNullValue()));
		} finally {
			// Don't let CMake run
			Job.getJobManager().cancel(CMakeBuildConfiguration.class);
			cmakeLists.delete(true, null);
			Job.getJobManager().endRule(root);
		}
	}

	/**
	 * Test that switching the launch bar to a project whose build configuration is already active configures CMake,
	 * although {@link CoreBuildLaunchBarTracker} does not set it active again.
	 */
	@Test
	public void descriptorChangeConfiguresAlreadyActiveConfig() throws Exception {
		ILaunchDescriptor descriptor = descriptorOf(project);
		IProject other = createCMakeProject(getName() + "Other");
		waitForLaunchBarTracker();
		launchBarManager.setActiveLaunchDescriptor(descriptorOf(other));
		waitForLaunchBarTracker();
		IBuildConfiguration active = project.getActiveBuildConfig();
		IFile cmakeLists = project.getFile("CMakeLists.txt");
		cmakeLists.create(new byte[0], true, false, null);
		CountDownLatch configureScheduled = new CountDownLatch(1);
		IJobChangeListener cancelConfigure = new JobChangeAdapter() {
			@Override
			public void aboutToRun(IJobChangeEvent event) {
				if (event.getJob().belongsTo(CMakeBuildConfiguration.class)) {
					// Only scheduling matters here, so don't let CMake run
					event.getJob().cancel();
					configureScheduled.countDown();
				}
			}
		};
		Job.getJobManager().addJobChangeListener(cancelConfigure);
		try {
			launchBarManager.setActiveLaunchDescriptor(descriptor);
			// The listener schedules the configure from a job of its own, which nothing can join
			assertThat("CMake configure not scheduled", configureScheduled.await(5, TimeUnit.SECONDS), is(true));
		} finally {
			// Nor for a configure scheduled later
			cmakeLists.delete(true, null);
			waitForLaunchBarTracker();
			Job.getJobManager().removeJobChangeListener(cancelConfigure);
		}
		// Otherwise setActive() configured, not the listener
		assertThat(project.getActiveBuildConfig(), is(active));
	}

	/**
	 * Calls the private <code>CMakeLaunchBarListener.configure()</code>.
	 */
	private Job configure(String mode, ILaunchTarget target) throws Exception {
		Method configure = CMakeLaunchBarListener.class.getDeclaredMethod("configure", IProject.class,
				ILaunchMode.class, ILaunchTarget.class);
		configure.setAccessible(true);
		return (Job) configure.invoke(new CMakeLaunchBarListener(), project,
				DebugPlugin.getDefault().getLaunchManager().getLaunchMode(mode), target);
	}

	private ILaunchDescriptor descriptorOf(IProject project) throws Exception {
		for (ILaunchDescriptor descriptor : launchBarManager.getLaunchDescriptors()) {
			if (project.equals(descriptor.getAdapter(IProject.class))) {
				return descriptor;
			}
		}
		throw new AssertionError("No launch descriptor for " + project.getName());
	}

	private static IProject createCMakeProject(String name) throws Exception {
		IProject project = ResourceHelper.createProject(name);
		IProjectDescription description = project.getDescription();
		description.setNatureIds(
				new String[] { CProjectNature.C_NATURE_ID, CCProjectNature.CC_NATURE_ID, CMakeNature.ID });
		project.setDescription(description, null);
		return project;
	}

	private static void waitForLaunchBarTracker() throws InterruptedException {
		Job.getJobManager().join(CoreBuildLaunchBarTracker.JOB_FAMILY_CORE_BUILD_LAUNCH_BAR_TRACKER, null);
	}
}
