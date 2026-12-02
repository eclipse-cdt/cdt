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

import java.util.Collection;

import org.eclipse.cdt.cmake.core.CMakeBuildConfiguration;
import org.eclipse.cdt.cmake.core.CMakeNature;
import org.eclipse.cdt.cmake.core.Messages;
import org.eclipse.cdt.core.build.ErrorBuildConfiguration;
import org.eclipse.cdt.core.build.ICBuildConfiguration;
import org.eclipse.cdt.core.build.ICBuildConfigurationManager;
import org.eclipse.cdt.core.build.IToolChain;
import org.eclipse.cdt.core.build.IToolChainManager;
import org.eclipse.core.resources.IBuildConfiguration;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.resources.ResourcesPlugin;
import org.eclipse.core.resources.WorkspaceJob;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.IProgressMonitor;
import org.eclipse.core.runtime.IStatus;
import org.eclipse.core.runtime.Status;
import org.eclipse.core.runtime.jobs.Job;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.debug.core.ILaunchMode;
import org.eclipse.launchbar.core.ILaunchBarListener;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.ILaunchDescriptor;
import org.eclipse.launchbar.core.target.ILaunchTarget;
import org.eclipse.launchbar.core.target.ILaunchTargetManager;

/**
 * Schedules CMake automatic configure when the launch bar switches to a descriptor whose build configuration is
 * already active: CoreBuildLaunchBarTracker then does not set it active again, so
 * {@link CMakeBuildConfiguration#setActive()} is not called. Mode and target changes always change the build
 * configuration, so <code>setActive()</code> covers them.
 */
public class CMakeLaunchBarListener implements ILaunchBarListener {

	/** ICDTLaunchConfigurationConstants.ATTR_PROJECT_NAME */
	private static final String ATTR_PROJECT_NAME = "org.eclipse.cdt.launch.PROJECT_ATTR"; //$NON-NLS-1$
	private final ILaunchBarManager launchBarManager = Activator.getService(ILaunchBarManager.class);

	@Override
	public void activeLaunchDescriptorChanged(ILaunchDescriptor descriptor) {
		try {
			ILaunchMode mode = launchBarManager.getActiveLaunchMode();
			ILaunchTarget target = launchBarManager.getActiveLaunchTarget();
			if (descriptor == null || mode == null || target == null) {
				return;
			}
			IProject project = getProject(descriptor, target);
			if (project == null || !project.isAccessible() || !project.hasNature(CMakeNature.ID)) {
				return;
			}
			Job job = new WorkspaceJob(Messages.CMakeLaunchBarListener_Job) {
				@Override
				public IStatus runInWorkspace(IProgressMonitor monitor) throws CoreException {
					if (project.isAccessible()) {
						configure(project, mode, target);
					}
					return Status.OK_STATUS;
				}
			};
			// Same rule as CoreBuildLaunchBarTracker, so the active build configuration is not read while it changes
			job.setRule(ResourcesPlugin.getWorkspace().getRoot());
			job.setSystem(true);
			job.schedule();
		} catch (CoreException e) {
			Activator.log(e);
		}
	}

	/**
	 * Schedules configuring the active build configuration of the project if it is the CMake build configuration that
	 * CoreBuildLaunchBarTracker picks for the mode and target. If it is not, the tracker has yet to switch to the one it
	 * picks, and {@link CMakeBuildConfiguration#setActive()} configures that one. So it does not matter which of the
	 * two runs first.
	 * <p>
	 * Nothing is scheduled when Automatic Configure is disabled.
	 *
	 * @return the scheduled configure job, or <code>null</code> if nothing was scheduled
	 * @throws CoreException if the project's build configurations cannot be read
	 */
	private Job configure(IProject project, ILaunchMode mode, ILaunchTarget target) throws CoreException {
		if (!CMakeUtils.isAutoConfigureEnabled() || Activator.getService(ILaunchTargetManager.class)
				.getLaunchTarget(target.getTypeId(), target.getId()) != target) {
			// Automatic Configure is off, or the target was removed or replaced
			return null;
		}
		Collection<IToolChain> toolChains = Activator.getService(IToolChainManager.class)
				.getToolChainsMatching(target.getAttributes());
		ICBuildConfigurationManager configManager = Activator.getService(ICBuildConfigurationManager.class);
		// The first match, as the tracker picks it
		for (IBuildConfiguration config : project.getBuildConfigs()) {
			ICBuildConfiguration cBuildConfig = configManager.getBuildConfiguration(config);
			if (cBuildConfig != null && !(cBuildConfig instanceof ErrorBuildConfiguration)
					&& mode.getIdentifier().equals(cBuildConfig.getLaunchMode())
					&& target.equals(cBuildConfig.getLaunchTarget())
					&& toolChains.contains(cBuildConfig.getToolChain())) {
				return cBuildConfig instanceof CMakeBuildConfiguration cmakeConfig
						&& config.equals(project.getActiveBuildConfig()) ? cmakeConfig.scheduleConfigure(false) : null;
			}
		}
		return null;
	}

	/**
	 * Finds the descriptor's project: its adapter, else the project attribute or first mapped resource of its launch
	 * configuration. The project found that way may not exist.
	 *
	 * @return the project, or <code>null</code> if none can be found
	 */
	private IProject getProject(ILaunchDescriptor descriptor, ILaunchTarget target) throws CoreException {
		IProject project = descriptor.getAdapter(IProject.class);
		if (project != null) {
			return project;
		}
		// e.g. a hardware debugging launch configuration of the project
		ILaunchConfiguration configuration = launchBarManager.getLaunchConfiguration(descriptor, target);
		if (configuration == null) {
			return null;
		}
		String projectName = configuration.getAttribute(ATTR_PROJECT_NAME, ""); //$NON-NLS-1$
		if (!projectName.isEmpty()) {
			return ResourcesPlugin.getWorkspace().getRoot().getProject(projectName);
		}
		IResource[] mappedResources = configuration.getMappedResources();
		return mappedResources != null && mappedResources.length > 0 ? mappedResources[0].getProject() : null;
	}
}
