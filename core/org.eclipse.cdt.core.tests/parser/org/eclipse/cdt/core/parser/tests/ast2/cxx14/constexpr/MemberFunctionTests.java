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

public abstract class MemberFunctionTests extends TestBase {
	public static class NonIndexingTests extends MemberFunctionTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends MemberFunctionTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testMemberFunctionCall_data = new String[] { //
			"""
						struct S {
							int x, y;
							constexpr int member() {
								return 4;
							}
						};
						constexpr int f() {
							S s{3,7};
							return s.member();
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testMemberFunctionCall() throws Exception {
		assertEvaluationEquals(4);
	}

	private static final String[] testMemberFunctionWithImplicitThis_data = new String[] { //
			"""
						struct S {
							int x, y;
							constexpr int member() {
								y++;
								return y;
							}
						};
						constexpr int f() {
							S s{3,7};
							return s.member();
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testMemberFunctionWithImplicitThis() throws Exception {
		assertEvaluationEquals(8);
	}

	private static final String[] testExternallyDefinedMemberFunction_data = new String[] { //
			"""
						class Point {
							int x, y;
						public:
							constexpr Point(int x, int y):x{x}, y{y} {}
							constexpr int getY() const;
						};
						constexpr int Point::getY() const { return y; }

						constexpr int f() {
						  Point p{4,5};
						  return p.getY();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testExternallyDefinedMemberFunction() throws Exception {
		assertEvaluationEquals(5);
	}

	private static final String[] testPlusEqualsWithinMemberFunction_data = new String[] { //
			"""
						class S {
							int x;
						public:
							constexpr S(int x):x{x} {}
							constexpr void inc() { x += 30; }
							constexpr int get() const { return x; }
						};

						constexpr int f() {
						  S s{20};
						  s.inc();
						  return s.get();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPlusEqualsWithinMemberFunction() throws Exception {
		assertEvaluationEquals(50);
	}

	private static final String[] testMemberAccessThroughThisPointer_data = new String[] { //
			"""
						class Point {
							int x, y;
						public:
							constexpr Point(int x, int y):x{x}, y{y} {}
							constexpr int getY() const { return this->y; }
						};
						constexpr int f() {
							Point p{10,40};
							return p.getY();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testMemberAccessThroughThisPointer() throws Exception {
		assertEvaluationEquals(40);
	}

	private static final String[] testNestedMemberFunctionCallsWithImplicitThis_data = new String[] { //
			"""
						struct S {
							int x, y;
							constexpr int member() {
								y = member2();
								return y;
							}
							constexpr int member2() {
								y++;
								return y;
							}
						};
						constexpr int f() {
							S s{3,7};
							return s.member();
						}
					""", //
			"""
						constexpr auto x = f();
					""" };

	@Test
	public void testNestedMemberFunctionCallsWithImplicitThis() throws Exception {
		assertEvaluationEquals(8);
	}

	private static final String[] testGlobalMemberFunctionCallFromConstexprFunction_data = new String[] { //
			"""
						struct S {
							constexpr S(int x, int y):x{x}, y{y*2} {}
							constexpr int getY() const {
								return y;
							}
						private:
							int x;
							int y;
						};

						constexpr S s{3, 5};
						constexpr int f() { return s.getY(); }
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testGlobalMemberFunctionCallFromConstexprFunction() throws Exception {
		assertEvaluationEquals(10);
	}

	private static final String[] testGlobalMemberFunctionCallFromGlobalConstexpr_data = new String[] { //
			"""
						struct S {
							constexpr S(int x, int y):x{x}, y{y*2} {}
							constexpr int getY() const {
								return y;
							}
						private:
							int x;
							int y;
						};
						constexpr S s{3, 5};
					""", //
			"""
						constexpr int x = s.getY();
					""" };

	@Test
	public void testGlobalMemberFunctionCallFromGlobalConstexpr() throws Exception {
		assertEvaluationEquals(10);
	}

	private static final String[] testManualAddMemberFunction_data = new String[] { //
			"""
						struct S {
							constexpr S(int x, int y):x{x}, y{y} {}
							constexpr int add(S const& other) const {
								return y + other.x * 2;
							}
						private:
							int x, y;
						};

						constexpr int f() {
							S s1{2, 5};
							S s2{5, 4};
					      return s1.add(s2);
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testManualAddMemberFunction() throws Exception {
		assertEvaluationEquals(15);
	}
}
