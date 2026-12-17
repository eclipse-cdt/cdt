/*******************************************************************************
 * Copyright (c) 2024, 2025 Renesas Electronics Europe and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/
package org.eclipse.cdt.core.build;

import static org.hamcrest.MatcherAssert.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.ArgumentMatchers.anyMap;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import org.eclipse.cdt.cmake.core.CMakeBuildConfiguration;
import org.eclipse.cdt.cmake.core.CMakeBuildConfigurationProvider;
import org.eclipse.cdt.cmake.core.CMakeNature;
import org.eclipse.cdt.core.CCProjectNature;
import org.eclipse.cdt.core.CCorePlugin;
import org.eclipse.cdt.core.CProjectNature;
import org.eclipse.cdt.core.parser.IScannerInfoProvider;
import org.eclipse.cdt.core.testplugin.ResourceHelper;
import org.eclipse.cdt.core.testplugin.util.BaseTestCase5;
import org.eclipse.cdt.core.testplugin.util.HeadlessConsoleExtension;
import org.eclipse.cdt.debug.core.CDebugCorePlugin;
import org.eclipse.cdt.debug.core.launch.CoreBuildLaunchBarTracker;
import org.eclipse.cdt.internal.core.build.CBuildConfigurationManager;
import org.eclipse.cdt.internal.core.language.settings.providers.LanguageSettingsScannerInfoProvider;
import org.eclipse.core.resources.IBuildConfiguration;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IProjectDescription;
import org.eclipse.core.runtime.ILog;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.NullProgressMonitor;
import org.eclipse.core.runtime.OperationCanceledException;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.debug.core.ILaunchManager;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.target.ILaunchTarget;
import org.eclipse.launchbar.core.target.ILaunchTargetManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

@ExtendWith(HeadlessConsoleExtension.class)
public class CBuildConfigurationManagerTests extends BaseTestCase5 {

	private static final long DEADLOCK_TIMEOUT_MS = 20000;

	private IProject project;
	private IToolChain mockToolchain;
	private ICBuildConfigurationManager configManager = CDebugCorePlugin.getService(ICBuildConfigurationManager.class);
	private ILaunchBarManager launchBarManager = CDebugCorePlugin.getService(ILaunchBarManager.class);
	private ILaunchTargetManager launchTargetManager = CDebugCorePlugin.getService(ILaunchTargetManager.class);
	private ILaunchTarget launchTarget;
	private IToolChainManager toolchainManager = CDebugCorePlugin.getService(IToolChainManager.class);

	@BeforeEach
	public void setup() throws Exception {
		// Create a CMake project
		project = createCMakeProject();
		// Setup a toolchain ready to use for creating the ICBuildConfiguration
		mockToolchain = mock(IToolChain.class);
		when(mockToolchain.getProperty(IToolChain.ATTR_OS)).thenReturn("osDummy");
		when(mockToolchain.getProperty(IToolChain.ATTR_ARCH)).thenReturn("archDummy");
		when(mockToolchain.getTypeId()).thenReturn("tc_typeId");
		when(mockToolchain.getId()).thenReturn("tcId");
		when(mockToolchain.getBuildConfigNameFragment()).thenReturn("buildConfigName");
	}

	/**
	 * Tests that CBuildConfigurationManager.getBuildConfiguration(IProject, IToolChain, String, IProgressMonitor)
	 * calls CCorePlugin.resetCachedScannerInfoProvider(IProject) after creating a new ICBuildConfiguration.
	 *
	 * Tests the following failure mode.
	 * When the project's active IBuildConfiguration has the default name and the chosen ICBuildConfigurationProvider.
	 * getCBuildConfiguration does not support the IBuildConfiguration.DEFAULT_CONFIG_NAME and returns null, this can
	 * cause the project's ScannerInfoProvider to become "stuck"
	 * (https://bugs.eclipse.org/bugs/show_bug.cgi?id=413357) on the wrong setting (eg
	 * LanguageSettingsScannerInfoProvider instead of ICBuildConfiguration) until Eclipse is restarted or the project
	 * is closed and reopened. When this happens, the indexer does not function.
	 *
	 * This problem may arise if an ISV contributes a ICBuildConfigurationProvider which has very specific naming
	 * conventions for it's build configurations.
	 *
	 * Test approach:
	 * The test requires that a faulty build configuration is setup for the project to trick the getScannerInfoProvider
	 * into thinking it's not a core build project. Typically ContainerGCCToolChainProvider may find a valid gcc toolchain
	 * and then the provider's getCBuildConfiguration will return a valid ICBuildConfiguration. So need to set the active
	 * build configuration to one which does not use the default name.
	 *
	 * (1)
	 * In a CMake project, add a new build configuration which doesn't use the default name and add this to the project
	 * using an invalid ICBuildConfiguration and set this as the active build configuration.
	 *
	 * (2)
	 * Later, when the indexer gets the project's active build configuration it is null and so the project's
	 * IScannerInfoProvider is set to the wrong type and is cached.
	 *
	 * (3)
	 * Later still, a new build configuration is created, this time with a valid ICBuildConfiguration, which is set as the
	 * project's active build configuration.
	 *
	 * (4)
	 * With the fix in place (resetCachedScannerInfoProvider), the next time the indexer gets the project's
	 * IScannerInfoProvider it will be recomputed and return the project's expected IScannerInfoProvider
	 * (ie: ICBuildConfiguration).
	 */
	@Test
	public void testResetCachedScannerInfoProvider() throws Exception {
		// (1) create a CMake project; performed in setup()

		CMakeBuildConfigurationProvider provider = new CMakeBuildConfigurationProvider();
		String buildConfigBaseName = "notDefaultName";
		// Create a new IBuildConfiguration with a name that is not the default name.
		IBuildConfiguration buildConfiguration = configManager.createBuildConfiguration(provider, project,
				buildConfigBaseName, new NullProgressMonitor());
		// Add the IBuildConfiguration/ICBuildConfiguration combo using an invalid ICBuildConfiguration
		configManager.addBuildConfiguration(buildConfiguration, null);
		// Set the IBuildConfiguration, with this name, as the active build config
		IProjectDescription description = project.getDescription();
		String buildConfigName = provider.getId() + "/" + buildConfigBaseName;
		description.setActiveBuildConfig(buildConfigName);
		project.setDescription(description, new NullProgressMonitor());

		// (2) The project's scannerInfoProvider is expected to be the wrong type here
		IScannerInfoProvider scannerInfoProvider = CCorePlugin.getDefault().getScannerInfoProvider(project);
		assertThat("scannerInfoProvider expected to be LanguageSettingsScannerInfoProvider",
				scannerInfoProvider instanceof LanguageSettingsScannerInfoProvider);

		// (3) Create the valid ICBuildConfiguration
		ILaunchTarget launchTarget = launchTargetManager.getLocalLaunchTarget();
		ICBuildConfiguration cBuildConfiguration = configManager.getBuildConfiguration(project, mockToolchain,
				ILaunchManager.RUN_MODE, launchTarget, new NullProgressMonitor());
		assertThat("The cBuildConfiguration should be of type CBuildConfiguration",
				cBuildConfiguration instanceof CBuildConfiguration);
		CBuildConfiguration cbc = (CBuildConfiguration) cBuildConfiguration;
		// Set this ICBuildConfiguration as the active build configuration
		cbc.setActive(new NullProgressMonitor());

		// (4) The project's scannerInfoProvider is expected to be the correct type here
		scannerInfoProvider = CCorePlugin.getDefault().getScannerInfoProvider(project);
		assertThat("scannerInfoProvider expected to be ICBuildConfiguration",
				scannerInfoProvider instanceof ICBuildConfiguration);
	}

	/**
	 * Test {@link CBuildConfigurationManager#getBuildConfiguration(IBuildConfiguration buildConfig)}
	 * IBuildConfigurations with a valid ICBuildConfiguration counterpart will be removed from
	 * the CBuildConfigurationManager.noConfigs Set.
	 */
	@Test
	public void testNoConfigs() throws Exception {
		// create a CMake project; performed in setup()

		// Create a new IBuildConfiguration.
		CMakeBuildConfigurationProvider provider = new CMakeBuildConfigurationProvider();
		// Caution: name must not be the same as the project name.
		String buildConfigBaseName = "testNoConfigs_new";
		IBuildConfiguration buildConfiguration = configManager.createBuildConfiguration(provider, project,
				buildConfigBaseName, new NullProgressMonitor());

		// Try to get ICBuildConfiguration, before the IBuildConfiguration/ICBuildConfiguration pair was
		// added to the build configuration manager. Such a getAdapter() call could happen in a parallel
		// process. It will fail and buildConfiguration will be placed in configManager.noConfigs
		ICBuildConfiguration cbConfig = buildConfiguration.getAdapter(ICBuildConfiguration.class);
		assertThat(cbConfig, is(nullValue()));

		// Create a new ICBuildConfiguration.
		// Note creation must be done after the above getAdapter() call, because the creation of the
		// ICBuildConfiguration can trigger an addBuildConfiguration() call (how?). Running getAdapter()
		// after may or may not return null, depending on timing, making this test flaky.
		String buildConfigName = provider.getId() + "/" + buildConfigBaseName;
		ILaunchTarget launchTarget = launchTargetManager.getLocalLaunchTarget();
		ICBuildConfiguration cBuildConfig = new CMakeBuildConfiguration(buildConfiguration, buildConfigName,
				mockToolchain, null, ILaunchManager.RUN_MODE, launchTarget);

		// Register the IBuildConfiguration/ICBuildConfiguration pair.
		configManager.addBuildConfiguration(buildConfiguration, cBuildConfig);

		// Get the ICBuildconfiguration counterpart
		cbConfig = buildConfiguration.getAdapter(ICBuildConfiguration.class);
		assertThat(cbConfig, equalTo(cBuildConfig));
	}

	/**
	 * Test {@link ICBuildConfigurationManager#getBuildConfiguration(IProject, IToolChain, String, ILaunchTarget, IProgressMonitor)}
	 *
	 * The new parameter, ILaunchTarget, was added in 9.0
	 */
	@Test
	public void getBuildConfiguration0() throws Exception {
		ILaunchTarget launchTarget = ILaunchTarget.NULL_TARGET;
		ICBuildConfiguration cBuildConfiguration = configManager.getBuildConfiguration(project, mockToolchain,
				ILaunchManager.DEBUG_MODE, launchTarget, new NullProgressMonitor());

		assertThat(cBuildConfiguration.getToolChain().getTypeId(), is("tc_typeId"));
		assertThat(cBuildConfiguration.getToolChain().getId(), is("tcId"));
		assertThat(cBuildConfiguration.getLaunchMode(), is(ILaunchManager.DEBUG_MODE));
		assertThat(cBuildConfiguration.getLaunchTarget(), is(launchTarget));
	}

	/**
	 * Test {@link ICBuildConfigurationManager#getBuildConfiguration(IProject, IToolChain, String, ILaunchTarget, IProgressMonitor)}
	 * is used correctly by CoreBuildLaunchBarTracker and that when the active launch target is changed, the active build
	 * configuration is set correctly containing the new launch target.
	 */
	@Test
	public void getBuildConfiguration1() throws Exception {
		/*
		 * After the project has been created, wait for the CoreBuildLaunchBarTracker to settle and finish processing.
		 */
		waitForLaunchBarTracker();

		// Currently active launch target before we change anything is expected to be "Local"
		assertThat(launchBarManager.getActiveLaunchTarget().getId(), is("Local"));
		// Uncomment following line if debugging tests
		//		System.out.println("Active launch target id before=" + launchBarManager.getActiveLaunchTarget().getId());

		launchTarget = launchTargetManager.addLaunchTarget(ILaunchTargetManager.localLaunchTargetTypeId, "id0");
		assertThat(launchTarget.getId(), is("id0"));

		/*
		 * After the launch target has been added, wait for the CoreBuildLaunchBarTracker to settle and finish processing.
		 */
		waitForLaunchBarTracker();

		/*
		 * Active launch target now is expected to be "id0"
		 */
		assertThat(launchBarManager.getActiveLaunchTarget(), is(notNullValue()));
		assertThat(launchBarManager.getActiveLaunchTarget().getId(), is("id0"));

		/*
		 * By now, the active Build Configuration should have been set using our new Launch Target.
		 * So test by getting the active Build Configuration and inspect it's launch target. Expected to be the new "id0" value.
		 */
		IBuildConfiguration buildConfig = project.getActiveBuildConfig();
		ICBuildConfiguration cBuildConfig = buildConfig.getAdapter(ICBuildConfiguration.class);
		assertThat(cBuildConfig, is(notNullValue()));
		// Check the active ICBuildConfiguration has the same launch target we set active previously
		ILaunchTarget actualLaunchTarget = cBuildConfig.getLaunchTarget();
		assertThat(actualLaunchTarget, is(notNullValue()));
		assertThat(actualLaunchTarget.getId(), is(launchTarget.getId()));
		assertThat(actualLaunchTarget.getTypeId(), is(launchTarget.getTypeId()));
		// Uncomment following line if debugging tests
		//		System.out.println("Active launch target id after=" + launchBarManager.getActiveLaunchTarget().getId());
	}

	/**
	 * Test that {@link ICBuildConfigurationManager#createBuildConfiguration} does not deadlock with the
	 * CoreBuildLaunchBarTracker job.
	 * See https://github.com/eclipse-cdt/cdt/issues/1533
	 *
	 * Before the fix, createBuildConfiguration locked CoreModel and then waited for the workspace root rule, while the
	 * tracker job held the root rule and waited for CoreModel. The test forces that order: the tracker job is paused
	 * in IToolChain.matches() (called while it holds the root rule) until the caller is blocked on the root rule.
	 */
	@Test
	public void createBuildConfigurationNoDeadlockWithLaunchBarTracker() throws Exception {
		AtomicReference<Boolean> isCallerBlocked = new AtomicReference<>();
		// After a CMake project is created, CoreBuildLaunchBarTracker will be triggered. Ignore it.
		waitForLaunchBarTracker();
		CMakeBuildConfigurationProvider provider = new CMakeBuildConfigurationProvider();
		NullProgressMonitor callerMonitor = new NullProgressMonitor();
		Runnable runnable = new Runnable() {
			@Override
			public void run() {
				try {
					configManager.createBuildConfiguration(provider, project, "fromCaller", callerMonitor);
				} catch (OperationCanceledException e) {
					// Do nothing as, this's expected to be cancelled by the test when deadlock occurred
				} catch (Exception e) {
					// Log other exception
					ILog.get().error(e.getLocalizedMessage(), e);
				}
			}
		};
		Thread caller = new Thread(runnable, "Creating BuildConfiguration"); //$NON-NLS-1$
		caller.setDaemon(true);
		// Pause the tracker job, while it holds the root rule, until the caller is blocked on the root rule
		CountDownLatch trackerPaused = new CountDownLatch(1);
		when(mockToolchain.matches(anyMap())).thenAnswer(invocation -> {
			Job job = Job.getJobManager().currentJob();
			if (job != null && job.belongsTo(CoreBuildLaunchBarTracker.JOB_FAMILY_CORE_BUILD_LAUNCH_BAR_TRACKER)
					&& trackerPaused.getCount() > 0) {
				trackerPaused.countDown();
				// wait until the caller is blocked
				isCallerBlocked.set(Boolean.valueOf(awaitBlockedOnSchedulingRule(caller)));
			}
			return true;
		});
		toolchainManager.getAllToolChains(); // initialize, so the added toolchain is used for matching
		toolchainManager.addToolChain(mockToolchain);
		// Add new active launch target to trigger CoreBuildLaunchBarTracker
		launchTarget = launchTargetManager.addLaunchTarget(ILaunchTargetManager.localLaunchTargetTypeId,
				"deadlockTarget"); //$NON-NLS-1$
		assertThat("Tracker job did not run", trackerPaused.await(DEADLOCK_TIMEOUT_MS, TimeUnit.MILLISECONDS));
		// After CoreBuildLaunchBarTracker job with Workspace rule start, start caller to createBuildConfiguration()
		caller.start();
		// Wait for timeout and check for deadlock
		caller.join(DEADLOCK_TIMEOUT_MS);
		// Caller still alive and a LaunchBarTracker job still exists -> deadlock occurred
		boolean deadlockOccured = caller.isAlive() && !joinCoreBuildLaunchBarTrackerJob();
		if (deadlockOccured) {
			// Break the deadlock so the test can continue
			callerMonitor.setCanceled(true);
			joinCoreBuildLaunchBarTrackerJob();
		}
		assertThat("Deadlock occurred", deadlockOccured, is(false)); //$NON-NLS-1$
		// Extra check in case Deadlock simulation failed:
		String err = "Deadlock simulation failed"; //$NON-NLS-1$
		// Make sure that the caller doesn't have error
		assertThat(err.concat(": Failed to create configuration"), //$NON-NLS-1$
				configManager.hasConfiguration(provider, project, "fromCaller"), is(true)); //$NON-NLS-1$
		// Make sure that caller is truly blocked
		assertThat(err.concat(": Caller never blocked"), isCallerBlocked.get(), is(Boolean.TRUE)); //$NON-NLS-1$
	}

	@AfterEach
	public void removeLaunchTarget() throws Exception {
		if (launchTarget != null) {
			launchTargetManager.removeLaunchTarget(launchTarget);
		}
	}

	@AfterEach
	public void removeMockToolchain() {
		toolchainManager.removeToolChain(mockToolchain);
	}

	private IProject createCMakeProject() throws Exception {
		// Create a  plain Eclipse project
		IProject project = ResourceHelper.createProject(this.getName());
		// Add C/C++ and CMake natures to make it a CMake project
		IProjectDescription description = project.getDescription();
		description.setNatureIds(
				new String[] { CProjectNature.C_NATURE_ID, CCProjectNature.CC_NATURE_ID, CMakeNature.ID });
		project.setDescription(description, null);
		return project;
	}

	private void waitForLaunchBarTracker() throws OperationCanceledException, InterruptedException {
		Job.getJobManager().join(CoreBuildLaunchBarTracker.JOB_FAMILY_CORE_BUILD_LAUNCH_BAR_TRACKER, null);
	}

	/**
	 * @return true if all CoreBuildLaunchBarTracker jobs finished within {@link #DEADLOCK_TIMEOUT_MS}
	 * @see {@link Job#join(long, IProgressMonitor)}
	 */
	private boolean joinCoreBuildLaunchBarTrackerJob() throws InterruptedException {
		for (Job job : Job.getJobManager().find(CoreBuildLaunchBarTracker.JOB_FAMILY_CORE_BUILD_LAUNCH_BAR_TRACKER)) {
			if (!job.join(DEADLOCK_TIMEOUT_MS, null)) {
				return Job.NONE == job.getState();
			}
		}
		return true;
	}

	/**
	 * Waits until the caller thread is blocked.
	 *
	 * @return true if the thread blocked within {@link #DEADLOCK_TIMEOUT_MS}
	 */
	private static boolean awaitBlockedOnSchedulingRule(Thread thread) throws InterruptedException {
		long timeout = System.currentTimeMillis() + DEADLOCK_TIMEOUT_MS;
		while (System.currentTimeMillis() < timeout && thread.getState() != Thread.State.TERMINATED) {
			Thread.State state = thread.getState();
			if (state == Thread.State.WAITING || state == Thread.State.TIMED_WAITING) {
				return true;
			}
			Thread.sleep(100);
		}
		return false;
	}
}
