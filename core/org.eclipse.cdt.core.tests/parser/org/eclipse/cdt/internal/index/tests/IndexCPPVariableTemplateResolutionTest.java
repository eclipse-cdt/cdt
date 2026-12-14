/*******************************************************************************
 * Copyright (c) 2015, 2016 Institute for Software, HSR Hochschule fuer Technik
 * Rapperswil, University of applied sciences.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Lukas Wegmann (IFS) - Initial API and implementation
 *******************************************************************************/
package org.eclipse.cdt.internal.index.tests;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.eclipse.cdt.core.dom.ast.IVariable;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPField;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPFieldTemplate;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPVariableInstance;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPVariableTemplate;
import org.eclipse.cdt.core.dom.ast.cpp.ICPPVariableTemplatePartialSpecialization;
import org.eclipse.cdt.core.index.IIndexBinding;
import org.junit.jupiter.api.Test;

public abstract class IndexCPPVariableTemplateResolutionTest extends IndexBindingResolutionTestBase {

	public static class SingleProjectTest extends IndexCPPVariableTemplateResolutionTest {
		public SingleProjectTest() {
			setStrategy(new SinglePDOMTestStrategy(true));
		}
	}

	public static class ProjectWithDepProjTest extends IndexCPPVariableTemplateResolutionTest {
		public ProjectWithDepProjTest() {
			setStrategy(new ReferencedProject(true));
		}

	}

	public IndexCPPVariableTemplateResolutionTest() {
		setStrategy(new ReferencedProject(true));
	}

	private static final String[] testVariableTemplateReference_data = new String[] { //
			"""
					 template<typename T> constexpr T pi = T(3);
					""", //
			"""
					 int f(){ return pi<int>; };
					""" };

	@Test
	public void testVariableTemplateReference() {
		checkBindings();
		ICPPVariableTemplate pi = getBindingFromASTName("pi", 0);
		ICPPVariableInstance piOfInt = getBindingFromASTName("pi<int>", 0);

		assertEquals(pi, piOfInt.getSpecializedBinding());
	}

	private static final String[] testFieldTemplateReference_data = new String[] { //
			"""
					 struct S {
					   template<typename T> static constexpr T pi = T(3);
					 };
					""", //
			"""
					 int f(){ return S::pi<int>; };
					""" };

	@Test
	public void testFieldTemplateReference() {
		checkBindings();
		ICPPFieldTemplate pi = getBindingFromASTName("pi", 0);
		ICPPVariableInstance piOfInt = getBindingFromASTName("pi<int>", 0);

		assertEquals(pi, piOfInt.getSpecializedBinding());
	}

	private static final String[] testExplicitVariableInstance_data = new String[] { //
			"""
					 template<typename T> constexpr T pi = T(3);
					 template constexpr int pi<int>;
					""", //
			"""
					 int f(){ return pi<int>; }
					""" };

	@Test
	public void testExplicitVariableInstance() {
		checkBindings();
		ICPPVariableTemplate pi = getBindingFromASTName("pi", 0);
		ICPPVariableInstance piOfInt = getBindingFromASTName("pi<int>", 0, ICPPVariableInstance.class,
				IIndexBinding.class);

		assertEquals(pi, piOfInt.getSpecializedBinding());
	}

	private static final String[] testExplicitFieldInstance_data = new String[] { //
			"""
					 struct S {
					   template<typename T> static constexpr T pi = T(3);
					 };
					 template constexpr double S::pi<double>;
					""", //
			"""
					 double f(){ return S::pi<double>; }
					""" };

	@Test
	public void testExplicitFieldInstance() {
		checkBindings();
		ICPPFieldTemplate pi = getBindingFromASTName("pi", 0);
		ICPPVariableInstance piOfDouble = getBindingFromASTName("pi<double>", 0, ICPPVariableInstance.class,
				ICPPField.class, IIndexBinding.class);

		assertEquals(pi, piOfDouble.getSpecializedBinding());
	}

	private static final String[] testVariableSpecialization_data = new String[] { //
			"""
					 template<typename T> constexpr T pi = T(3);
					 template<> constexpr int pi<int> = 4;
					""", //
			"""
					 int f(){ return pi<int>; }
					""" };

	@Test
	public void testVariableSpecialization() {
		checkBindings();
		ICPPVariableTemplate pi = getBindingFromASTName("pi", 0);
		ICPPVariableInstance piOfInt = getBindingFromASTName("pi<int>", 0, ICPPVariableInstance.class,
				IIndexBinding.class);

		assertEquals(pi, piOfInt.getSpecializedBinding());
	}

	private static final String[] testFieldSpecialization_data = new String[] { //
			"""
					 struct S {
					   template<typename T> static constexpr T pi = T(3);
					 };
					 template<> constexpr double S::pi<double> = 4;
					""", //
			"""
					 double f(){ return S::pi<double>; }
					""" };

	@Test
	public void testFieldSpecialization() {
		checkBindings();
		ICPPFieldTemplate pi = getBindingFromASTName("pi", 0);
		ICPPVariableInstance piOfDouble = getBindingFromASTName("pi<double>", 0, ICPPVariableInstance.class,
				ICPPField.class, IIndexBinding.class);

		assertEquals(pi, piOfDouble.getSpecializedBinding());
	}

	private static final String[] testFieldSpecializationInRef_data = new String[] { //
			"""
					 struct S {
					   template<typename T> static constexpr T pi = T(3);
					 };
					""", //
			"""
					 template<> constexpr double S::pi<double> = 4;
					""" };

	@Test
	public void testFieldSpecializationInRef() {
		checkBindings();
		ICPPVariableInstance piOfDouble = getBindingFromASTName("pi<double>", 0, ICPPVariableInstance.class,
				ICPPField.class);
	}

	private static final String[] testVariableTemplatePartialSpecialization_data = new String[] { //
			"""
					 template<typename T, int I> T c = T(I);
					 template<int I> float c<float, I> = float(I);
					""", //
			"""
					 float f() { return c<float, 100>; }
					""" };

	@Test
	public void testVariableTemplatePartialSpecialization() {
		checkBindings();
		ICPPVariableTemplate c = getBindingFromASTName("c", 0);

		ICPPVariableInstance cOfFloat = getBindingFromASTName("c<float, 100>", 0, ICPPVariableInstance.class);

		assertInstance(cOfFloat.getSpecializedBinding(), ICPPVariableTemplatePartialSpecialization.class,
				IIndexBinding.class);

		assertEquals(c,
				((ICPPVariableTemplatePartialSpecialization) cOfFloat.getSpecializedBinding()).getPrimaryTemplate());
	}

	private static final String[] testVariableTemplatePartialSpecialization2_data = new String[] { //
			"""
					 template<typename T> T c = T(1);
					 template<typename T> T* c<T*> = T(10);
					""", //
			"""
					 float f() { return c<int*>; }
					""" };

	@Test
	public void testVariableTemplatePartialSpecialization2() {
		checkBindings();
		ICPPVariableTemplate c = getBindingFromASTName("c", 0);

		ICPPVariableInstance cOfIntPtr = getBindingFromASTName("c<int*>", 0, ICPPVariableInstance.class);

		assertInstance(cOfIntPtr.getSpecializedBinding(), ICPPVariableTemplatePartialSpecialization.class,
				IIndexBinding.class);

		assertEquals(c,
				((ICPPVariableTemplatePartialSpecialization) cOfIntPtr.getSpecializedBinding()).getPrimaryTemplate());
	}

	private static final String[] testFieldTemplatePartialSpecialization_data = new String[] { //
			"""
					 struct S {
					   template<typename T, int I> static constexpr T c = T(I);
					 };
					 template<int I> constexpr float S::c<float, I> = float(I);
					""", //
			"""
					 float f() { return S::c<float, 100>; }
					""" };

	@Test
	public void testFieldTemplatePartialSpecialization() {
		checkBindings();
		ICPPVariableTemplate c = getBindingFromASTName("c", 0);

		ICPPVariableInstance cOfIntPtr = getBindingFromASTName("c<float, 100>", 0, ICPPVariableInstance.class,
				ICPPField.class);

		assertInstance(cOfIntPtr.getSpecializedBinding(), ICPPVariableTemplatePartialSpecialization.class,
				IIndexBinding.class, ICPPField.class);

		assertEquals(c.getClass(), ((ICPPVariableTemplatePartialSpecialization) cOfIntPtr.getSpecializedBinding())
				.getPrimaryTemplate().getClass());
	}

	private static final String[] testStorageOfUninstantiatedValue_bug486671_data = new String[] { //
			"""
					  template <typename T>
					  constexpr bool templ = true;
					""", //
			"""
					  struct A {};
					  constexpr bool waldo = templ<A>;
					""" };

	@Test
	public void testStorageOfUninstantiatedValue_bug486671() {
		checkBindings();
		IVariable waldo = getBindingFromASTName("waldo", 5);
		assertVariableValue(waldo, 1);
	}
}
