/*******************************************************************************
 * Copyright (c) 2008, 2013 Institute for Software, HSR Hochschule fuer Technik
 * Rapperswil, University of applied sciences and others
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Institute for Software - initial API and implementation
 *     Sergey Prigogin (Google)
 *******************************************************************************/
package org.eclipse.cdt.ui.tests.refactoring.implementmethod;

import org.eclipse.cdt.internal.ui.refactoring.CRefactoring;
import org.eclipse.cdt.internal.ui.refactoring.implementmethod.ImplementMethodRefactoring;
import org.eclipse.cdt.ui.tests.refactoring.RefactoringTestBase;

import junit.framework.Test;

/**
 * Tests for Extract Local Variable refactoring.
 */
public class ImplementMethodRefactoringTest extends RefactoringTestBase {

	public ImplementMethodRefactoringTest() {
		super();
	}

	public ImplementMethodRefactoringTest(String name) {
		super(name);
	}

	public static Test suite() {
		return suite(ImplementMethodRefactoringTest.class);
	}

	@Override
	protected CRefactoring createRefactoring() {
		return new ImplementMethodRefactoring(getSelectedTranslationUnit(), getSelection(), getCProject());
	}

	private static final String testParameterWithDefaultValue_data = """
			A.h
			class X {
			public:
				bool /*$*/a(int = 100)/*$$*/ const;
			};
			====================
			class X {
			public:
				bool a(int = 100) const;
			};

			inline bool X::a(int int1) const {
			}
			""";

	public void testParameterWithDefaultValue() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String testConstMethod_data = """
			A.h
			class X {
			public:
				bool /*$*/xy(int, int i)/*$$*/ const;
			};
			====================
			class X {
			public:
				bool xy(int, int i) const;
			};

			inline bool X::xy(int int1, int i) const {
			}
			""";

	public void testConstMethod() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String[] testTestIfTemplateMethodStaysInHeader_data = new String[] { //
			"""
					A.h
					template<class T>
					class A {
					public:
						/*$*/void test();/*$$*/
					};
					====================
					template<class T>
					class A {
					public:
						void test();
					};

					template<class T>
					inline void A<T>::test() {
					}
					""", //
			"""
					A.cpp
					#include "A.h"
					====================
					#include "A.h"
					""" };

	public void testTestIfTemplateMethodStaysInHeader() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String testClassTemplateMemberFunctions_data = """
			A.h
			template<class T>
			class A {
			public:
			    A();
			    /*$*/void test();/*$$*/
			};

			template<class T>
			A<T>::A() {
			}
			====================
			template<class T>
			class A {
			public:
			    A();
			    void test();
			};

			template<class T>
			A<T>::A() {
			}

			template<class T>
			inline void A<T>::test() {
			}
			""";

	public void testClassTemplateMemberFunctions() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String[] testMemberClass_data = new String[] { //
			"""
					A.h

					class Demo {
						class SubClass {
							/*$*/void test();/*$$*/
						};
					};

					""", //
			"""
					A.cpp
					#include "A.h"
					====================
					#include "A.h"

					void Demo::SubClass::test() {
					}
					""" };

	public void testMemberClass() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String testNoImplementationFile_data = """
			A.h
			class A {
			public:
				/*$*/void test();/*$$*/
			};
			====================
			class A {
			public:
				void test();
			};

			inline void A::test() {
			}
			""";

	public void testNoImplementationFile() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String[] testDeclaredInOtherwiseEmptyClass_data = new String[] { //
			"""
					A.h
					class A {
					public:
						/*$*/void test();/*$$*/
					};
					====================
					class A {
					public:
						void test();
					};
					""", //
			"""
					A.cpp
					====================
					void A::test() {
					}
					""" };

	public void testDeclaredInOtherwiseEmptyClass() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testExistingNamespace_data = new String[] { //
			"""
					A.h
					namespace Namespace {

					class ClassInNamespace {
					public:
						int test();
						/*$*/void test2();/*$$*/
					};

					}
					""", //
			"""
					A.cpp
					#include "A.h"

					namespace Namespace {

					int ClassInNamespace::test() {
						return 5;
					}

					}
					====================
					#include "A.h"

					namespace Namespace {

					int ClassInNamespace::test() {
						return 5;
					}

					void ClassInNamespace::test2() {
					}

					}
					""" };

	public void testExistingNamespace() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testVirtualMethodBetweenCtorAndDtor_data = new String[] { //
			"""
					A.h
					#ifndef A_H_
					#define A_H_

					class A {
					public:
						A();
						/*$*/virtual void foo();/*$$*/
						~A();
					};

					#endif /*A_H_*/
					""", //
			"""
					A.cpp
					#include "A.h"

					A::A() {
					}

					A::~A() {
					}
					====================
					#include "A.h"

					A::A() {
					}

					void A::foo() {
					}

					A::~A() {
					}
					""" };

	public void testVirtualMethodBetweenCtorAndDtor() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testFunctionAtStartOfSourceFile_data = new String[] { //
			"""
					A.h
					/*$*/void function();/*$$*/
					void function_with_impl();
					""", //
			"""
					A.cpp
					#include "A.h"
					void function_with_impl() {
					}
					====================
					#include "A.h"

					void function() {
					}

					void function_with_impl() {
					}
					""" };

	public void testFunctionAtStartOfSourceFile() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testLastMethodInClass_data = new String[] { //
			"""
					A.h
					#ifndef A_H_
					#define A_H_

					class A {
					public:
						A();
						/*$*/void foo();/*$$*/
					};

					#endif /*A_H_*/
					""", //
			"""
					A.cpp
					#include "A.h"

					A::A() {
					}
					====================
					#include "A.h"

					A::A() {
					}

					void A::foo() {
					}
					""" };

	public void testLastMethodInClass() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testFirstMethodInClass_data = new String[] { //
			"""
					A.h
					#ifndef A_H_
					#define A_H_

					class A {
					public:
						/*$*/void foo() const;/*$$*/
						A();
					};

					#endif /*A_H_*/
					""", //
			"""
					A.cpp
					#include "A.h"

					A::A() {
					}
					====================
					#include "A.h"

					void A::foo() const {
					}

					A::A() {
					}
					""" };

	public void testFirstMethodInClass() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testWithIntReturnValue_data = new String[] { //
			"""
					A.h
					#ifndef A_H_
					#define A_H_

					class A {
					public:
						A();
						/*$*/int foo();/*$$*/
					};

					#endif /*A_H_*/
					""", //
			"""
					A.cpp
					#include "A.h"

					A::A() {
					}
					====================
					#include "A.h"

					A::A() {
					}

					int A::foo() {
					}
					""" };

	public void testWithIntReturnValue() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testWithTwoIntParameters_data = new String[] { //
			"""
					A.h
					#ifndef A_H_
					#define A_H_

					class A {
					public:
						A();
						/*$*/int foo(int param1, int param2);/*$$*/
					};

					#endif /*A_H_*/
					""", //
			"""
					A.cpp
					#include "A.h"

					A::A() {
					}
					====================
					#include "A.h"

					A::A() {
					}

					int A::foo(int param1, int param2) {
					}
					""" };

	public void testWithTwoIntParameters() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String testDefinedInHeader_data = """
			A.h
			class A {
			public:
				A();
				/*$*/void test();/*$$*/
			};

			A::A() {
			}
			====================
			class A {
			public:
				A();
				void test();
			};

			A::A() {
			}

			inline void A::test() {
			}
			""";

	public void testDefinedInHeader() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String[] testFunctionAtEndOfSourceFile_data = new String[] { //
			"""
					A.h
					void function_with_impl();
					/*$*/void function();/*$$*/
					""", //
			"""
					A.cpp
					void function_with_impl() {
					}
					====================
					void function_with_impl() {
					}

					void function() {
					}
					""" };

	public void testFunctionAtEndOfSourceFile() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testNamespace_data = new String[] { //
			"""
					A.h
					namespace Namespace  {

					class ClassInNamespace {
					public:
						int other_test();
						/*$*/void test();/*$$*/
					};

					}
					""", //
			"""
					A.cpp
					#include "A.h"
					void Namespace::ClassInNamespace::other_test() {
					}
					====================
					#include "A.h"
					void Namespace::ClassInNamespace::other_test() {
					}

					void Namespace::ClassInNamespace::test() {
					}
					""" };

	public void testNamespace() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testFunctionWithinNamespace_data = new String[] { //
			"""
					A.h
					namespace OuterSpace {
					namespace Namespace {

					int test();
					/*$*/int test2();/*$$*/

					}
					}
					""", //
			"""
					A.cpp
					#include "A.h"
					namespace OuterSpace {

					int Namespace::test() {
					}

					}
					====================
					#include "A.h"
					namespace OuterSpace {

					int Namespace::test() {
					}

					int Namespace::test2() {
					}

					}
					""" };

	public void testFunctionWithinNamespace() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testFunctionWithinNamespaces_data = new String[] { //
			"""
					A.h
					namespace OuterSpace {
					namespace Namespace	{

					int test();
					/*$*/int test2();/*$$*/

					}
					}
					""", //
			"""
					A.cpp
					#include "A.h"
					namespace OuterSpace {
					namespace Namespace {

					int test() {
					}

					}
					}
					====================
					#include "A.h"
					namespace OuterSpace {
					namespace Namespace {

					int test() {
					}

					int test2() {
					}

					}
					}
					""" };

	public void testFunctionWithinNamespaces() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String testMethodOfTemplateClass_data = """
			A.h
			template<class T, class U>
			class A {
			public:
			    A();
			    /*$*/void test();/*$$*/
			};

			template<class T, class U>
			A<T, U>::A() {
			}
			====================
			template<class T, class U>
			class A {
			public:
			    A();
			    void test();
			};

			template<class T, class U>
			A<T, U>::A() {
			}

			template<class T, class U>
			inline void A<T, U>::test() {
			}
			""";

	public void testMethodOfTemplateClass() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String[] testWithDefaultParameters_data = new String[] { //
			"""
					A.h

					class Class {
					public:
						/*$*/void test(int param1, int param2 = 5, int param3 = 10);/*$$*/
					};

					""", //
			"""
					A.cpp
					#include "A.h"
					====================
					#include "A.h"

					void Class::test(int param1, int param2, int param3) {
					}
					""" };

	public void testWithDefaultParameters() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testStaticMethod_data = new String[] { //
			"""
					A.h

					class Class {
					public:
						/*$*/static void test();/*$$*/
					};

					""", //
			"""
					A.cpp
					#include "A.h"
					====================
					#include "A.h"

					void Class::test() {
					}
					""" };

	public void testStaticMethod() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testPointerReturnValue_Bug238253_data = new String[] { //
			"""
					A.h

					class TestClass {
					public:
						/*$*/int* get(char *val);/*$$*/
					};

					""", //
			"""
					A.cpp
					#include "A.h"
					====================
					#include "A.h"

					int* TestClass::get(char *val) {
					}
					""" };

	public void testPointerReturnValue_Bug238253() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testVoidParameter_Bug238554_data = new String[] { //
			"""
					A.h

					class Test {
					public:
						/*$*/void doNothing(void);/*$$*/
					};

					""", //
			"""
					A.cpp
					#include "A.h"
					====================
					#include "A.h"

					void Test::doNothing(void) {
					}
					""" };

	public void testVoidParameter_Bug238554() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String testNameQualification_Bug282989_data = """
			TestClass.h
			#ifndef TESTCLASS_H_
			#define TESTCLASS_H_

			namespace nspace {

			class TestClass {
				void /*$*/testMethod()/*$$*/;
			};

			}

			#endif /* TESTCLASS_H_ */
			====================
			#ifndef TESTCLASS_H_
			#define TESTCLASS_H_

			namespace nspace {

			class TestClass {
				void testMethod();
			};

			}

			inline void nspace::TestClass::testMethod() {
			}

			#endif /* TESTCLASS_H_ */
			""";

	public void testNameQualification_Bug282989() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String[] testNestedClass_Bug290110_data = new String[] { //
			"""
					A.h
					#ifndef A_H_
					#define A_H_

					namespace n1 {
					namespace n2 {

					class A {
					public:
						A();
						~A();
						void testmethod(int x);

					protected:
						class B {
						public:
							void /*$*/testmethod2()/*$$*/;
						};
					};

					}
					}


					#endif /* A_H_ */
					""", //
			"""
					A.cpp
					#include "A.h"

					namespace n1 {
					namespace n2 {

					A::A() {
					}

					A::~A() {
					}

					}
					}
					====================
					#include "A.h"

					namespace n1 {
					namespace n2 {

					A::A() {
					}

					A::~A() {
					}

					}
					}

					void n1::n2::A::B::testmethod2() {
					}
					""" };

	public void testNestedClass_Bug290110() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testEmptyImplementationFile_Bug337040_data = new String[] { //
			"""
					A.h

					class TestClass {
					public:
						/*$*/void foo();/*$$*/
					};

					""", //
			"""
					A.cxx
					====================
					void TestClass::foo() {
					}
					""" };

	public void testEmptyImplementationFile_Bug337040() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String testTemplateFunction_Bug355006_data = """
			A.h

			/*$*/template<typename T>
			void func(T&);/*$$*/
			====================

			template<typename T>
			void func(T&);

			template<typename T>
			inline void func(T&) {
			}
			""";

	public void testTemplateFunction_Bug355006() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String[] testExplicitConstructor_Bug363111_data = new String[] { //
			"""
					A.h

					class TestClass {
					public:
						/*$*/explicit TestClass();/*$$*/
					};

					""", //
			"""
					A.cpp
					====================
					TestClass::TestClass() {
					}
					""" };

	public void testExplicitConstructor_Bug363111() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testEmptyThowsClause_Bug393833_data = new String[] { //
			"""
					A.h

					class TestClass {
					public:
						/*$*/void foo() throw ();/*$$*/
					};

					""", //
			"""
					A.cpp
					====================
					void TestClass::foo() throw () {
					}
					""" };

	public void testEmptyThowsClause_Bug393833() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testNonEmptyThowsClause_Bug393833_data = new String[] { //
			"""
					A.h

					class TestClass {
					public:
						/*$*/void foo() throw (TestClass);/*$$*/
					};

					""", //
			"""
					A.cpp
					====================
					void TestClass::foo() throw (TestClass) {
					}
					""" };

	public void testNonEmptyThowsClause_Bug393833() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String testTemplateParameters_Bug510289_data = """
			A.h
			template <int N>
			struct Waldo {
			    /*$*/void find();/*$$*/
			};

			====================
			template <int N>
			struct Waldo {
			    void find();
			};

			template<int N>
			inline void Waldo<N>::find() {
			}
			""";

	public void testTemplateParameters_Bug510289() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String testTemplateTemplateParameters_Bug510289_data = """
			A.h
			template <template<class> class N>
			struct Waldo {
			    /*$*/void find();/*$$*/
			};

			====================
			template <template<class> class N>
			struct Waldo {
			    void find();
			};

			template<template<class > class N>
			inline void Waldo<N>::find() {
			}
			""";

	public void testTemplateTemplateParameters_Bug510289() throws Exception {
		expectedFinalInfos = 1;
		assertRefactoringSuccess();
	}

	private static final String[] testFreeFunctionWithVarArgs_Bug384793_data = new String[] { //
			"""
					A.h

					/*$*/int PrintfToStdStr(const char *pszFmt, ...);/*$$*/

					""", //
			"""
					A.cpp
					====================
					int PrintfToStdStr(const char *pszFmt, ...) {
					}
					""" };

	public void testFreeFunctionWithVarArgs_Bug384793() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testWithInnerEnum_Bug452809_data = new String[] { //
			"""
					A.h

					class TestClass {
					public:
						enum Inner {
							ENUM_1,
							ENUM_2
						};
						/*$*/Inner foo();/*$$*/
					};

					""", //
			"""
					A.cpp
					====================
					TestClass::Inner TestClass::foo() {
					}
					""" };

	public void testWithInnerEnum_Bug452809() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testNamespaceAlreadyInDefinition_Bug434677_data = new String[] { //
			"""
					A.h

					namespace N {
					struct A {
						/*$*/void waldo();/*$$*/
					};
					}
					""", //
			"""
					A.cpp
					#include "A.h"
					namespace N {}
					====================
					#include "A.h"
					namespace N {
					void A::waldo() {
					}

					}
					""" };

	public void testNamespaceAlreadyInDefinition_Bug434677() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testNoexpect_Bug562722_data = new String[] { //
			"""
					A.h

					struct A {
						/*$*/void waldo() noexcept;/*$$*/
					};
					""", //
			"""
					A.cpp
					#include "A.h"
					====================
					#include "A.h"

					void A::waldo() noexcept {
					}
					""" };

	public void testNoexpect_Bug562722() throws Exception {
		assertRefactoringSuccess();
	}

	private static final String[] testWithClassAsReturnType_Bug562896_data = new String[] { //
			"""
					A.h

					struct Test {};
					class TestClass {
					public:
						/*$*/Test foo();/*$$*/
					};

					""", //
			"""
					A.cpp
					====================
					Test TestClass::foo() {
					}
					""" };

	public void testWithClassAsReturnType_Bug562896() throws Exception {
		assertRefactoringSuccess();
	}
}
