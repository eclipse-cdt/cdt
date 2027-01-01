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

import org.junit.jupiter.api.Test;

public abstract class MemberVariableTests extends TestBase {
	public static class NonIndexingTests extends MemberVariableTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends MemberVariableTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testIncrementOnCompositeValues_data = new String[] { //
			"""
					 struct Point { int x, y; };
					 constexpr int f() {
					 	Point p{ 2, 4 };
					 	p.x++;
					 	return p.x;
					 }
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testIncrementOnCompositeValues() throws Exception {
		assertEvaluationEquals(3);
	}

	private static final String[] testMemberAccessWithConstObject_data = new String[] { //
			"""
						struct S {
							int x, y;
						};
						constexpr int f() {
							const S s{3,7};
							return s.y;
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testMemberAccessWithConstObject() throws Exception {
		assertEvaluationEquals(7);
	}

	private static final String[] testGlobalMemberAccessFromConstexprFunction_data = new String[] { //
			"""
						struct S {
							int x, y;
						};
						constexpr S s{5, 6};
					  constexpr int f() { return s.y; }
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testGlobalMemberAccessFromConstexprFunction() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testGlobalMemberAccessFromGlobalConstexpr_data = new String[] { //
			"""
						struct S {
							int x, y;
						};
						constexpr S s{5, 6};
					""", //
			"""
						constexpr auto x = s.y;
					""" };

	@Test
	public void testGlobalMemberAccessFromGlobalConstexpr() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testFieldDependsOnOtherField_data = new String[] { //
			"""
						struct T {
							constexpr T(int x):x{2*x}{}
							int x;
						};
						struct S {
							T t{5};
							int i = t.x * 2;
						};
						constexpr int f() {
							S s{};
							return s.i;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testFieldDependsOnOtherField() throws Exception {
		assertEvaluationEquals(20);
	}

	private static final String[] testMemberInitializationWithoutUserDefinedCtor_data = new String[] { //
			"""
						class S {
							int arr[4]{2,4,6,8};
						public:
					 		constexpr int *getPtr() {
					   		return arr;
					    	}
						};
						constexpr int f() {
					 		S s{};
					  	int *ptr = s.getPtr()+2;
					    	return *ptr;
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testMemberInitializationWithoutUserDefinedCtor() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testAccessOfStaticField_data = new String[] { //
			"""
					    struct S {
					    	static const int x = 5;
					    };
					    constexpr int f() {
					    	return S::x;
					    }
					""", //
			"""
					    constexpr int x = f();
					""" };

	@Test
	public void testAccessOfStaticField() throws Exception {
		assertEvaluationEquals(5);
	}
}
