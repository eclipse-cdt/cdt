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

public abstract class UnaryOperatorOverloadingTests extends TestBase {
	public static class NonIndexingTests extends UnaryOperatorOverloadingTests {
		public NonIndexingTests() {
			setStrategy(new NonIndexingTestStrategy());
		}
	}

	public static class SingleProjectTests extends UnaryOperatorOverloadingTests {
		public SingleProjectTests() {
			setStrategy(new SinglePDOMTestStrategy(true, false));
		}
	}

	private static final String[] testPrefixIncrementAsMemberFunction_data = new String[] { //
			"""
						class Point {
							int x, y;
						public:
							constexpr Point(int x, int y):x{x}, y{y} {}
							constexpr Point& operator++() {
								++x;
						  		++y;
						  		return *this;
							}
							constexpr int getY() const { return y; }
						};

						constexpr int f() {
						  Point p{4,5};
						  ++p;
						  return p.getY();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPrefixIncrementAsMemberFunction() throws Exception {
		assertEvaluationEquals(6);
	}

	private static final String[] testPrefixIncrementAsNonMemberFunction_data = new String[] { //
			"""
						class Point {
						  int x, y;
						  friend constexpr Point& operator++(Point&);
						public:
						  constexpr Point(int x, int y):x{x}, y{y} {}
						  constexpr int getY() const {
						    return y;
						  }
						};

						constexpr Point& operator++(Point& p) {
						  ++p.x;
						  ++p.y;
						  return p;
						}

						constexpr int f() {
						  Point p{4,5};
						  ++p;
						  return p.getY();
						}
					""", //
			"""
						constexpr int x = f();
					""" };

	@Test
	public void testPrefixIncrementAsNonMemberFunction() throws Exception {
		assertEvaluationEquals(6);
	}
}
