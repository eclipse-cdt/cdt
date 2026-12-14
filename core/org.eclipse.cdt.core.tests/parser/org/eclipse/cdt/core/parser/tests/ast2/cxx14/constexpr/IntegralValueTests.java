/*******************************************************************************
* Copyright (c) 2016 Institute for Software, HSR Hochschule fuer Technik
* Rapperswil, University of applied sciences and others
*
* This program and the accompanying materials
* are made available under the terms of the Eclipse Public License 2.0
* which accompanies this distribution, and is available at
* https://www.eclipse.org/legal/epl-2.0/
*
* SPDX-License-Identifier: EPL-2.0
*******************************************************************************/
package org.eclipse.cdt.core.parser.tests.ast2.cxx14.constexpr;

import org.eclipse.cdt.core.testplugin.TestScannerProvider;
import org.eclipse.cdt.internal.core.dom.parser.IntegralValue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

public abstract class IntegralValueTests extends TestBase {
	public static class NonIndexingTests extends IntegralValueTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends IntegralValueTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	@Override
	@BeforeEach
	protected void setUpStrategy() throws Exception {
		TestScannerProvider.sDefinedSymbols.put("__SIZEOF_SHORT__", "2");
		TestScannerProvider.sDefinedSymbols.put("__SIZEOF_INT__", "4");
		TestScannerProvider.sDefinedSymbols.put("__SIZEOF_LONG__", "8");
		TestScannerProvider.sDefinedSymbols.put("__SIZEOF_LONG_LONG__", "8");
		TestScannerProvider.sDefinedSymbols.put("__SIZEOF_POINTER__", "8");
		super.setUpStrategy();
	}

	private static final String testIntDefaultValue_data = """
				constexpr auto x = int{} + int();
			""";

	@Test
	public void testIntDefaultValue() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String[] testIntValueInitialization_data = new String[] { //
			"""
						constexpr auto f() {
							int x{};
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testIntValueInitialization() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String testLongDefaultValue_data = """
				constexpr auto x = long{} + long();
			""";

	@Test
	public void testLongDefaultValue() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String[] testLongValueInitialization_data = new String[] { //
			"""
						constexpr auto f() {
							long x{};
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testLongValueInitialization() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String testShortDefaultValue_data = """
				constexpr auto x = short{} + short();
			""";

	@Test
	public void testShortDefaultValue() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String[] testShortValueInitialization_data = new String[] { //
			"""
						constexpr auto f() {
							short x{};
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testShortValueInitialization() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String testBooleanDefaulValue_data = """
				constexpr auto x = bool{} + bool();
			""";

	@Test
	public void testBooleanDefaulValue() throws Exception {
		assertEvaluationEquals(false);
	}

	private static final String[] testBoolValueInitialization_data = new String[] { //
			"""
						constexpr auto f() {
							bool x{};
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testBoolValueInitialization() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String testCharDefaultValue_data = """
				constexpr auto x = char{} + char();
			""";

	@Test
	public void testCharDefaultValue() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String[] testCharValueInitialization_data = new String[] { //
			"""
						constexpr auto f() {
							char x{'c'};
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testCharValueInitialization() throws Exception {
		assertEvaluationEquals('c');
	}

	private static final String[] testDeclarationWithEqualsInitializerInSequence_data = new String[] { //
			"""
					 constexpr int mul(int op1, int op2) {
					   int result = op1 * op2;
					   return result;
					 }
					""", //
			"""
					 constexpr int x = mul(2, 5);
					""" };

	@Test
	public void testDeclarationWithEqualsInitializerInSequence() throws Exception {
		assertEvaluationEquals(10);
	}

	private static final String[] testDeclarationWithDefaultInitializationInSequence_data = new String[] { //
			"""
					 constexpr int mul(int op1, int op2) {
					   int intermediate1 { op1 };
					   int intermediate2 { op2 };
					   return intermediate1 * intermediate2;
					 }
					""", //
			"""
					 constexpr int x = mul(2, 5);
					""" };

	@Test
	public void testDeclarationWithDefaultInitializationInSequence() throws Exception {
		assertEvaluationEquals(10);
	}

	private static final String[] testDirectInitializationOnFundamentalTypes_data = new String[] { //
			"""
					 constexpr int f() {
					   int i(5);
						 i++;
					   return i;
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testDirectInitializationOnFundamentalTypes() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testUseOfUninitializedVariableIsError_data = new String[] { //
			"""
					 constexpr int f() {
					   int invalid;
					   return invalid;
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testUseOfUninitializedVariableIsError() throws Exception {
		assertEvaluationEquals(IntegralValue.UNKNOWN);
	}

	private static final String[] testDeclarationWithMultipleDeclarators_data = new String[] { //
			"""
						constexpr auto f() {
							int x = 1, y = 1, z = 1;
							return x + y + z;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testDeclarationWithMultipleDeclarators() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testSimpleTypeConstructionInitializerList_data = new String[] { //
			"""
						constexpr int f() {
							int i{5};
							i++;
							return i;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testSimpleTypeConstructionInitializerList() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testSimpleTypeConstructionConstructorInitializer_data = new String[] { //
			"""
						constexpr int f() {
							int i(5);
							i++;
							return i;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testSimpleTypeConstructionConstructorInitializer() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testSimpleTypeConstructionEqualsInitializer1_data = new String[] { //
			"""
						constexpr int f() {
							int i = 5;
							i++;
							return i;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testSimpleTypeConstructionEqualsInitializer1() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testSimpleTypeConstructionEqualsInitializer2_data = new String[] { //
			"""
						constexpr int f() {
							int i = {5};
							i++;
							return i;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testSimpleTypeConstructionEqualsInitializer2() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testCopyInitialization_data = new String[] { //
			"""
					 constexpr int f() {
						int a { 3 };
					  int b = a;
					  b++;
					  return a + b;
					 }
					""", //
			"""
					 constexpr int x = f();
					""" };

	@Test
	public void testCopyInitialization() throws Exception {
		assertEvaluationEquals(7);
	}

	private static final String[] testMultipleDeclaratorsInOneDeclaration_data = new String[] { //
			"""
					  constexpr int f() {
							int y = 0, x = 5;
							x++;
							return x;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testMultipleDeclaratorsInOneDeclaration() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testSimpleTypeConstructorExpression1_data = new String[] { //
			"""
						constexpr int f() {
							return int{5};
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testSimpleTypeConstructorExpression1() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String[] testSideEffects2_data = new String[] { //
			"""
						constexpr int f() {
							int a { 1 };   // declaration
							a = ++a * ++a; // assignment / side effects
							return a;      // returns 6
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testSideEffects2() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testAccessGlobalVariableFromGlobalConstexpr_data = new String[] { //
			"""
					  constexpr int x = 2;
					""", //
			"""
						constexpr int y = x * 4;
					""" };

	@Test
	public void testAccessGlobalVariableFromGlobalConstexpr() throws Exception {
		assertEvaluationEquals(8);
	}

	private static final String[] testAccessGlobalVariableFromConstexprFunction_data = new String[] { //
			"""
					  constexpr int x = 2;
					  constexpr int f() { return x * 4; }
					""", //
			"""
						constexpr int y = f();
					""" };

	@Test
	public void testAccessGlobalVariableFromConstexprFunction() throws Exception {
		assertEvaluationEquals(8);
	}

	private static final String testHexLiteral_data = """
				constexpr int x = 0x2a;
			""";

	@Test
	public void testHexLiteral() throws Exception {
		assertEvaluationEquals(42);
	}

	private static final String testBuiltinFfs_data = """
			 constexpr int x = __builtin_ffs(0) + __builtin_ffs(16);
			""";

	@Test
	public void testBuiltinFfs() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String testBuiltinFfsNarrowing_data = """
			 constexpr int x = __builtin_ffs(0x100000000);
			""";

	@Test
	public void testBuiltinFfsNarrowing() throws Exception {
		assertEvaluationEquals(0);
	}

	private static final String testBuiltinFfsl_data = """
			 constexpr int x = __builtin_ffsl(0x100000000);
			""";

	@Test
	public void testBuiltinFfsl() throws Exception {
		assertEvaluationEquals(33);
	}

	private static final String testBuiltinCtz_data = """
			 constexpr int x = __builtin_ctz(16);
			""";

	@Test
	public void testBuiltinCtz() throws Exception {
		assertEvaluationEquals(4);
	}

	private static final String testBuiltinPopcount_data = """
			 constexpr int x = __builtin_popcount(128 + 32 + 8 + 4 + 2);
			""";

	@Test
	public void testBuiltinPopcount() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String testBuiltinPopcountHighBitSet_data = """
			 constexpr int x = __builtin_popcountl(0x80000001);
			""";

	@Test
	public void testBuiltinPopcountHighBitSet() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String testBuiltinPopcountlHighBitSet_data = """
			 constexpr int x = __builtin_popcountl(0x8000000000000001);
			""";

	@Test
	public void testBuiltinPopcountlHighBitSet() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String testBuiltinPopcountllHighBitSet_data = """
			 constexpr int x = __builtin_popcountll(0x8000000000000001);
			""";

	@Test
	public void testBuiltinPopcountllHighBitSet() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String testBuiltinParity_data = """
			 constexpr int x = __builtin_parity(128 + 32 + 8 + 4 + 2) + __builtin_parity(64) + __builtin_parity(0);
			""";

	@Test
	public void testBuiltinParity() throws Exception {
		assertEvaluationEquals(2);
	}

	private static final String testBuiltinAbs_data = """
			 constexpr int x = __builtin_abs(700) + __builtin_abs(50);
			""";

	@Test
	public void testBuiltinAbs() throws Exception {
		assertEvaluationEquals(750);
	}

	private static final String testBuiltinAbsNegativeInput_data = """
			 constexpr int x = __builtin_abs(-1);
			""";

	@Test
	public void testBuiltinAbsNegativeInput() throws Exception {
		assertEvaluationEquals(1);
	}

	private static final String testBuiltinAbsNarrowing_data = """
			 constexpr int x = __builtin_abs(0xFFFFFFFF);
			""";

	@Test
	public void testBuiltinAbsNarrowing() throws Exception {
		assertEvaluationEquals(1);
	}

	private static final String testBuiltinClrsb_data = """
			 constexpr int x = __builtin_clrsb(0xFFFFFFFF);
			""";

	@Test
	public void testBuiltinClrsb() throws Exception {
		assertEvaluationEquals(31);
	}

	private static final String testBuiltinClrsbPositive_data = """
			 constexpr int x = __builtin_clrsb(555);
			""";

	@Test
	public void testBuiltinClrsbPositive() throws Exception {
		assertEvaluationEquals(21);
	}

	private static final String testBuiltinClz_data = """
			 constexpr int x = __builtin_clz(0x8000);
			""";

	@Test
	public void testBuiltinClz() throws Exception {
		assertEvaluationEquals(16);
	}

	private static final String testBuiltinClzNegative_data = """
			 constexpr int x = __builtin_clz(-17);
			""";

	@Test
	public void testBuiltinClzNegative() throws Exception {
		assertEvaluationEquals(0);
	}
}
