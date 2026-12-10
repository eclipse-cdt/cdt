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
package org.eclipse.launchbar.ui.controls.internal;

import org.eclipse.cdt.core.model.IArchive;
import org.eclipse.cdt.core.model.IArchiveContainer;
import org.eclipse.cdt.core.model.IBinary;
import org.eclipse.cdt.core.model.IBinaryContainer;
import org.eclipse.core.resources.IProject;
import org.eclipse.core.resources.IResource;
import org.eclipse.core.runtime.Adapters;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.debug.core.ILaunchConfiguration;
import org.eclipse.jface.preference.IPreferenceStore;
import org.eclipse.jface.util.IPropertyChangeListener;
import org.eclipse.jface.util.PropertyChangeEvent;
import org.eclipse.jface.viewers.ISelection;
import org.eclipse.jface.viewers.IStructuredSelection;
import org.eclipse.jface.viewers.ITreeSelection;
import org.eclipse.jface.viewers.TreePath;
import org.eclipse.launchbar.core.ILaunchBarManager;
import org.eclipse.launchbar.core.ILaunchDescriptor;
import org.eclipse.swt.widgets.Display;
import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPartListener;
import org.eclipse.ui.IPartService;
import org.eclipse.ui.ISelectionListener;
import org.eclipse.ui.ISelectionService;
import org.eclipse.ui.IWorkbenchPart;
import org.eclipse.ui.IWorkingSet;
import org.eclipse.ui.PlatformUI;

/**
 * Keeps the Launch Bar in step with the Project Explorer selection while the
 * {@link Activator#PREF_LINK_PROJECT_EXPLORER} preference is enabled.
 * <p>
 * Selecting a project, or any resource within it, makes a launch descriptor
 * belonging to that project active. The active descriptor is kept if it already
 * belongs to the project; otherwise the most recently used descriptor of the
 * project is chosen. Linking never creates descriptors and only changes the
 * active descriptor.
 * <p>
 * Only a selection made in Project Explorer links. When Project Explorer is
 * activated, for example on a perspective switch, the workbench sends its
 * current selection to the selection listeners again; that is ignored, so that
 * it does not override a descriptor chosen in the Launch Bar since.
 */
public class ProjectExplorerLinker {

	private final ISelectionService selectionService;
	private final IPartService partService;
	private final ILaunchBarManager manager;
	private final IPreferenceStore store;
	private final ISelectionListener selectionListener = this::selectionChanged;
	private final IPropertyChangeListener preferenceListener = this::preferenceChanged;
	private final IPartListener partListener = new IPartListener() {
		@Override
		public void partActivated(IWorkbenchPart part) {
			projectExplorerActivated(part);
		}

		@Override
		public void partBroughtToTop(IWorkbenchPart part) {
		}

		@Override
		public void partClosed(IWorkbenchPart part) {
		}

		@Override
		public void partDeactivated(IWorkbenchPart part) {
		}

		@Override
		public void partOpened(IWorkbenchPart part) {
		}
	};
	private boolean listening;
	/**
	 * Set while Project Explorer is being activated, to ignore the selection the
	 * workbench sends again.
	 */
	private boolean activating;

	/**
	 * @param selectionService the selection service of the workbench window
	 * @param partService      the part service of the same workbench window
	 * @param manager          the Launch Bar manager
	 * @param store            the preference store holding
	 *                         {@link Activator#PREF_LINK_PROJECT_EXPLORER}
	 */
	public ProjectExplorerLinker(ISelectionService selectionService, IPartService partService,
			ILaunchBarManager manager, IPreferenceStore store) {
		this.selectionService = selectionService;
		this.partService = partService;
		this.manager = manager;
		this.store = store;
	}

	/**
	 * Starts listening to the preference, and to the Project Explorer selection
	 * if linking is enabled. Starting does not change the Launch Bar; only a
	 * subsequent selection change does.
	 */
	public void start() {
		store.addPropertyChangeListener(preferenceListener);
		runInUIThread(this::updateListening);
	}

	public void dispose() {
		store.removePropertyChangeListener(preferenceListener);
		runInUIThread(() -> {
			if (listening) {
				stopListening();
			}
		});
	}

	private void preferenceChanged(PropertyChangeEvent event) {
		if (Activator.PREF_LINK_PROJECT_EXPLORER.equals(event.getProperty())) {
			runInUIThread(this::updateListening);
		}
	}

	private void updateListening() {
		boolean enabled = store.getBoolean(Activator.PREF_LINK_PROJECT_EXPLORER);
		if (enabled && !listening) {
			partService.addPartListener(partListener);
			selectionService.addPostSelectionListener(IPageLayout.ID_PROJECT_EXPLORER, selectionListener);
			listening = true;
		} else if (!enabled && listening) {
			stopListening();
		}
	}

	private void stopListening() {
		selectionService.removePostSelectionListener(IPageLayout.ID_PROJECT_EXPLORER, selectionListener);
		partService.removePartListener(partListener);
		listening = false;
		activating = false;
	}

	/**
	 * When a part is activated, the workbench first notifies the part listeners
	 * and then sends the part's current selection to the selection listeners,
	 * in the same UI event. That selection is not a change, so the next one
	 * received during this event is ignored.
	 */
	private void projectExplorerActivated(IWorkbenchPart part) {
		if (part != null && IPageLayout.ID_PROJECT_EXPLORER.equals(part.getSite().getId())) {
			activating = true;
			// In case no selection follows
			PlatformUI.getWorkbench().getDisplay().asyncExec(() -> activating = false);
		}
	}

	private void selectionChanged(IWorkbenchPart part, ISelection selection) {
		if (activating) {
			activating = false;
			return;
		}
		IProject project = getSelectedProject(selection);
		if (project == null) {
			return;
		}
		try {
			ILaunchDescriptor descriptor = chooseDescriptor(project, manager.getActiveLaunchDescriptor(),
					manager.getLaunchDescriptors());
			if (descriptor != null) {
				manager.setActiveLaunchDescriptor(descriptor);
			}
		} catch (CoreException e) {
			Activator.log(e);
		}
	}

	/**
	 * Returns the single open project that all selected elements belong to, or
	 * {@code null} if the selection is empty, spans several projects, or
	 * contains an element that should not trigger linking.
	 * <p>
	 * For a tree selection, such as Project Explorer's, every element on the
	 * path to a selected element is checked, so that elements nested under a
	 * Binaries or Archives node (for example the source files listed under a
	 * binary) are ignored too.
	 */
	private static IProject getSelectedProject(ISelection selection) {
		if (!(selection instanceof IStructuredSelection structuredSelection) || structuredSelection.isEmpty()) {
			return null;
		}
		if (selection instanceof ITreeSelection treeSelection) {
			for (TreePath path : treeSelection.getPaths()) {
				for (int i = 0; i < path.getSegmentCount(); i++) {
					if (isBinaryElement(path.getSegment(i))) {
						return null;
					}
				}
			}
		}
		IProject result = null;
		for (Object element : structuredSelection) {
			IProject project = getProject(element);
			if (project == null) {
				return null;
			}
			if (result == null) {
				result = project;
			} else if (!result.equals(project)) {
				return null;
			}
		}
		return result;
	}

	/**
	 * Returns the open project containing the element, or {@code null} if the
	 * element is a working set, a CDT binary element, or does not resolve to an
	 * open project.
	 */
	private static IProject getProject(Object element) {
		if (element == null || element instanceof IWorkingSet || isBinaryElement(element)) {
			return null;
		}
		IResource resource = Adapters.adapt(element, IResource.class);
		if (resource == null) {
			return null;
		}
		IProject project = resource.getProject();
		return project != null && project.isOpen() ? project : null;
	}

	/**
	 * Chooses the descriptor to make active for the selected project.
	 *
	 * @param project     the selected project
	 * @param active      the currently active descriptor, may be {@code null}
	 * @param descriptors all descriptors, most recently used first, as returned
	 *                    by {@link ILaunchBarManager#getLaunchDescriptors()}
	 * @return the descriptor to make active, or {@code null} to leave the Launch
	 *         Bar unchanged
	 */
	private static ILaunchDescriptor chooseDescriptor(IProject project, ILaunchDescriptor active,
			ILaunchDescriptor[] descriptors) {
		if (active != null && belongsTo(active, project)) {
			return null;
		}
		if (descriptors != null) {
			for (ILaunchDescriptor descriptor : descriptors) {
				if (belongsTo(descriptor, project)) {
					return descriptor;
				}
			}
		}
		return null;
	}

	/**
	 * Returns whether the descriptor belongs to the project.
	 * <p>
	 * A descriptor that adapts to a project belongs to that project only, even if
	 * its launch configuration also maps resources in other projects; otherwise
	 * selecting another project could show an entry named after this one. A
	 * descriptor that adapts to no project belongs to the projects of its launch
	 * configuration's mapped resources.
	 */
	private static boolean belongsTo(ILaunchDescriptor descriptor, IProject project) {
		IProject descriptorProject = descriptor.getAdapter(IProject.class);
		if (descriptorProject != null) {
			return descriptorProject.equals(project);
		}
		ILaunchConfiguration configuration = descriptor.getAdapter(ILaunchConfiguration.class);
		if (configuration != null) {
			try {
				IResource[] resources = configuration.getMappedResources();
				if (resources != null) {
					for (IResource resource : resources) {
						if (project.equals(resource.getProject())) {
							return true;
						}
					}
				}
			} catch (CoreException e) {
				Activator.log(e);
			}
		}
		return false;
	}

	/**
	 * Returns whether the element is one of the CDT elements shown under the
	 * Binaries and Archives nodes. Selections of these elements are reserved for
	 * executable selection and do not trigger linking.
	 */
	private static boolean isBinaryElement(Object element) {
		return element instanceof IBinary || element instanceof IBinaryContainer || element instanceof IArchive
				|| element instanceof IArchiveContainer;
	}

	private static void runInUIThread(Runnable runnable) {
		if (Display.getCurrent() != null) {
			runnable.run();
		} else {
			PlatformUI.getWorkbench().getDisplay().syncExec(runnable);
		}
	}
}
