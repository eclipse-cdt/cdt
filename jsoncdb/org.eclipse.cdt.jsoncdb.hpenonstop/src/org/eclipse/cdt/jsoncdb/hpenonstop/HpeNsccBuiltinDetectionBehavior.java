/*******************************************************************************
 * Copyright (c) 2026 Martin Weber.
 *
 * Content is provided to you under the terms and conditions of the Eclipse Public License Version 2.0 "EPL".
 * A copy of the EPL is available at http://www.eclipse.org/legal/epl-2.0.
 *
 * SPDX-License-Identifier: EPL-2.0
 *******************************************************************************/

package org.eclipse.cdt.jsoncdb.hpenonstop;

import java.util.Arrays;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.eclipse.cdt.jsoncdb.core.participant.Arglets.IncludePathGeneric;
import org.eclipse.cdt.jsoncdb.core.participant.Arglets.NameOptionMatcher;
import org.eclipse.cdt.jsoncdb.core.participant.DefaultToolCommandlineParser;
import org.eclipse.cdt.jsoncdb.core.participant.IArglet;
import org.eclipse.cdt.jsoncdb.core.participant.IRawSourceFileInfoCollector;
import org.eclipse.cdt.jsoncdb.core.participant.builtins.IBuiltinsDetectionBehavior;
import org.eclipse.cdt.jsoncdb.core.participant.builtins.IBuiltinsOutputProcessor;
import org.eclipse.core.runtime.IPath;
import org.eclipse.core.runtime.Path;

/**
 * The {link IBuiltinsDetectionBehavior} for the NVidia CUDA compiler.
 *
 * @author Martin Weber
 */
class HpeNsccBuiltinDetectionBehavior implements IBuiltinsDetectionBehavior {
	// -E -Wccomfe=--list_macros for macros, -Wverbose for include paths
	@SuppressWarnings("nls")
	private final List<String> enablingArgs = Arrays.asList("-E", "-Wccomfe=--list_macros");

	@Override
	public List<String> getBuiltinsOutputEnablingArgs() {
		return enablingArgs;
	}

	@Override
	public IBuiltinsOutputProcessor createCompilerOutputProcessor() {
		return new NsccOutputProcessor();
	}

	@Override
	public boolean suppressErrormessage() {
		// report an error, if the compiler does not understand the arguments that
		// enable built-in detection
		return false;
	}

	/**
	 * A {link IBuiltinsOutputProcessor} for the nscc compiler.
	 *
	 * @author Martin Weber
	 */
	private static class NsccOutputProcessor implements IBuiltinsOutputProcessor {
		private final Pattern pattern = Pattern.compile("/ccomfe(.exe)? "); //$NON-NLS-1$

		@Override
		public void processLine(String line, IRawSourceFileInfoCollector infoCollector) {
			// grab line 'nscc: running /usr/cmplr/ccomfe.exe -ZO1 -Zg0 -m -Zf -E -n \
			// -I/usr/include --list_macros empty.c'
			// and parse the '-I' options
			Matcher matcher = pattern.matcher(line);
			if (matcher.lookingAt()) {
				DefaultToolCommandlineParser inclParser = new DefaultToolCommandlineParser(null, null,
						new IncludePath());
				inclParser.processArgs(new Path(""), line.substring(matcher.end())); //$NON-NLS-1$
			}
		}
	}

	/**
	 * Extracts the system include paths from the compiler output.
	 */
	private static class IncludePath extends IncludePathGeneric implements IArglet {
		/** matches an include path with quoted directory. Name in matcher group 2 */
		@SuppressWarnings("nls")
		private static final String REGEX_INCLUDEPATH_QUOTED_DIR = "\\s*([\"'])(.+?)\\1";
		/**
		 * matches an include path with unquoted directory. Name in matcher group 1
		 */
		@SuppressWarnings("nls")
		private static final String REGEX_INCLUDEPATH_UNQUOTED_DIR = "\\s*([^\\s]+)";

		@SuppressWarnings("nls")
		private static final NameOptionMatcher[] optionMatchers = {
				/* quoted directory */
				new NameOptionMatcher("-I" + REGEX_INCLUDEPATH_QUOTED_DIR, 2),
				/* unquoted directory */
				new NameOptionMatcher("-I" + REGEX_INCLUDEPATH_UNQUOTED_DIR, 1) };

		/*-
		 * @see org.eclipse.cdt.jsoncdb.core.participant.IArglet.processArgument(IArgumentCollector, IPath, String)
		 */
		@Override
		public int processArgument(IArgumentCollector resultCollector, IPath cwd, String argsLine) {
			return processArgument(true, resultCollector, cwd, argsLine, optionMatchers);
		}
	}
}
