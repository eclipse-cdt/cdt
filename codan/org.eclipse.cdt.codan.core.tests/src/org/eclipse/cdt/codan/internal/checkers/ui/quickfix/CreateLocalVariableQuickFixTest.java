/*******************************************************************************
 * Copyright (c) 2010, 2011 Tomasz Wesolowski and others
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Tomasz Wesolowski - initial API and implementation
 *******************************************************************************/
package org.eclipse.cdt.codan.internal.checkers.ui.quickfix;

import org.eclipse.cdt.codan.internal.checkers.ProblemBindingChecker;
import org.eclipse.cdt.codan.ui.AbstractCodanCMarkerResolution;

/**
 * @author Tomasz Wesolowski
 */
public class CreateLocalVariableQuickFixTest extends QuickFixTestCase {
	@SuppressWarnings("restriction")
	@Override
	protected AbstractCodanCMarkerResolution createQuickFix() {
		return new QuickFixCreateLocalVariable();
	}

	@Override
	public boolean isCpp() {
		return true;
	}

	@Override
	public void setUp() throws Exception {
		super.setUp();
		enableProblems(ProblemBindingChecker.ERR_ID_FieldResolutionProblem,
				ProblemBindingChecker.ERR_ID_MethodResolutionProblem,
				ProblemBindingChecker.ERR_ID_VariableResolutionProblem);
	}

	private static final String testChar_data = """
			 void func() {
			 aChar = 'a';
			 }
			""";

	public void testChar() throws Exception {
		loadcode(getAboveComment());
		String result = runQuickFixOneFile();
		assertContainedIn("char aChar;", result); //$NON-NLS-1$
	}

	private static final String testDouble_data = """
			 void func() {
			 aDouble = 40.;
			 }
			""";

	public void testDouble() throws Exception {
		loadcode(getAboveComment());
		String result = runQuickFixOneFile();
		assertContainedIn("double aDouble;", result); //$NON-NLS-1$
	}

	private static final String testString_data = """
			 void func() {
			 aString = "foo";
			 }
			""";

	public void testString() throws Exception {
		loadcode(getAboveComment());
		String result = runQuickFixOneFile();
		assertContainedIn("const char *aString;", result); //$NON-NLS-1$
	}

	private static final String testWString_data = """
			 void func() {
			 aWString = L"foo";
			 }
			""";

	public void testWString() throws Exception {
		loadcode(getAboveComment());
		String result = runQuickFixOneFile();
		assertContainedIn("const wchar_t *aWString;", result); //$NON-NLS-1$
	}

	private static final String testFuncPtr_data = """
			 void func() {
			 aFuncPtr = func;
			 }
			""";

	public void testFuncPtr() throws Exception {
		loadcode(getAboveComment());
		String result = runQuickFixOneFile();
		assertContainedIn("void (*aFuncPtr)();", result); //$NON-NLS-1$
	}

	private static final String testInMethodCall_data = """
			class Foo {
			  void bar(char);
			};
			void func() {
			Foo foo;
			foo.bar(aChar);
			}
			""";

	public void testInMethodCall() throws Exception {
		loadcode(getAboveComment());
		indexFiles();
		String result = runQuickFixOneFile();
		assertContainedIn("char aChar", result); //$NON-NLS-1$
	}

	private static final String testIsNotApplicableInGlobalScope_525250_data = """
			int global = undefined;
			""";

	public void testIsNotApplicableInGlobalScope_525250() throws Exception {
		loadcode(getAboveComment());
		indexFiles();
		calculateQuickFixApplicability();
		assertIsApplicableForAllMarkers(false);
	}

	private static final String testIsNotApplicableInClassScope_525250_data = """
			class Test{
			  int mem = var;
			};
			""";

	public void testIsNotApplicableInClassScope_525250() throws Exception {
		loadcode(getAboveComment());
		indexFiles();
		calculateQuickFixApplicability();
		assertIsApplicableForAllMarkers(false);
	}
}
