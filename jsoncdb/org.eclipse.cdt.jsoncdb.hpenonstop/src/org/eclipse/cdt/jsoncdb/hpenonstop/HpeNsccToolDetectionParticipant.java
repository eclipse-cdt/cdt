/*******************************************************************************
 * Copyright (c) 2026 Martin Weber.
 *
 * Content is provided to you under the terms and conditions of the Eclipse Public License Version 2.0 "EPL".
 * A copy of the EPL is available at http://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/

package org.eclipse.cdt.jsoncdb.hpenonstop;

import java.util.regex.Pattern;

import org.eclipse.cdt.jsoncdb.core.participant.Arglets;
import org.eclipse.cdt.jsoncdb.core.participant.Arglets.BuiltinDetectionArgsGeneric;
import org.eclipse.cdt.jsoncdb.core.participant.DefaultToolCommandlineParser;
import org.eclipse.cdt.jsoncdb.core.participant.DefaultToolDetectionParticipant;
import org.eclipse.cdt.jsoncdb.core.participant.IArglet;
import org.eclipse.cdt.jsoncdb.core.participant.ResponseFileArglets;
import org.eclipse.core.runtime.IPath;

/**
 * HPE NonStop nscc C & C++.
 *
 * @author Martin Weber
 */
public class HpeNsccToolDetectionParticipant extends DefaultToolDetectionParticipant {

	public HpeNsccToolDetectionParticipant() {
		super("nscc", true, "exe", new ToolCommandlineParser()); //$NON-NLS-1$ //$NON-NLS-2$
	}

	private static class ToolCommandlineParser extends DefaultToolCommandlineParser {

		private static final IArglet[] arglets = { new Arglets.IncludePath_C_POSIX(), new Arglets.MacroDefine_C_POSIX(),
				new Arglets.MacroUndefine_C_POSIX(), new BuiltinsAffectingArglet() };

		private ToolCommandlineParser() {
			super(new ResponseFileArglets.At(), new HpeNsccBuiltinDetectionBehavior(), arglets);
		}
	}

	////////////////////////////////////////////////////////////
	/**
	 * A tool argument parser capable to parse compiler options that affect built-in detection (e.g. the language
	 * standard {@code -Wstd=xxx}).
	 */
	private static class BuiltinsAffectingArglet extends BuiltinDetectionArgsGeneric implements IArglet {
		@SuppressWarnings("nls")
		private static final Pattern[] optionPatterns = { //
				Pattern.compile("-Wstd=\\S+"), //
				Pattern.compile("−Wcall_shared"), //
				Pattern.compile("−Wshared"), //
				Pattern.compile("-Wilp32"), //
				Pattern.compile("-Wilp64"), //
				Pattern.compile("-Wput_model"), //
				Pattern.compile("-Wklt_model"), //
				Pattern.compile("-Wthread"), //
				Pattern.compile("-WRVU=\\\\S+"), //
				Pattern.compile("-Wsystype=\\\\S+"),//
		};

		/*-
		 * @see org.eclipse.cdt.jsoncdb.core.participant.IArglet#processArgs(java.lang.String)
		 */
		@Override
		public int processArgument(IArgumentCollector resultCollector, IPath cwd, String argsLine) {
			return processArgument(resultCollector, argsLine, optionPatterns);
		}
	}
}
