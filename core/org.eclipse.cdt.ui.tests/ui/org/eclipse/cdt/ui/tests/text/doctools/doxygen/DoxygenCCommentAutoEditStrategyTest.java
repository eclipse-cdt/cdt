/*******************************************************************************
 * Copyright (c) 2006, 2020 Wind River Systems, Inc. and others.
 *
 * This program and the accompanying materials
 * are made available under the terms of the Eclipse Public License 2.0
 * which accompanies this distribution, and is available at
 * https://www.eclipse.org/legal/epl-2.0/
 *
 * SPDX-License-Identifier: EPL-2.0
 *
 * Contributors:
 *     Anton Leherbauer (Wind River Systems) - initial API and implementation
 *     Sergey Prigogin (Google)
 *     Andrew Ferguson (Symbian)
 *     Marco Stornelli <marco.stornelli@gmail.com> - Bug 333134
 *     Alexander Fedorov <alexander.fedorov@arsysop.ru> - Bug 333134, Bug 559193
 *******************************************************************************/
package org.eclipse.cdt.ui.tests.text.doctools.doxygen;

import java.util.HashMap;

import org.eclipse.cdt.core.CCorePlugin;
import org.eclipse.cdt.core.model.CoreModel;
import org.eclipse.cdt.core.model.ICProject;
import org.eclipse.cdt.core.model.ITranslationUnit;
import org.eclipse.cdt.core.testplugin.CProjectHelper;
import org.eclipse.cdt.core.testplugin.util.TestSourceReader;
import org.eclipse.cdt.doxygen.DoxygenMetadata;
import org.eclipse.cdt.doxygen.core.DoxygenPreferences;
import org.eclipse.cdt.internal.core.model.TranslationUnit;
import org.eclipse.cdt.internal.ui.text.CAutoIndentStrategy;
import org.eclipse.cdt.internal.ui.text.CTextTools;
import org.eclipse.cdt.ui.CUIPlugin;
import org.eclipse.cdt.ui.tests.text.AbstractAutoEditTest;
import org.eclipse.cdt.ui.text.ICPartitions;
import org.eclipse.cdt.ui.text.doctools.DefaultMultilineCommentAutoEditStrategy;
import org.eclipse.cdt.ui.text.doctools.doxygen.DoxygenMultilineAutoEditStrategy;
import org.eclipse.core.resources.IFile;
import org.eclipse.core.runtime.CoreException;
import org.eclipse.core.runtime.preferences.IPreferenceMetadataStore;
import org.eclipse.e4.core.contexts.EclipseContextFactory;
import org.eclipse.jface.text.BadLocationException;
import org.eclipse.jface.text.Document;
import org.eclipse.jface.text.IDocument;

import junit.framework.Test;

/**
 * Testing the auto indent strategies.
 */
public class DoxygenCCommentAutoEditStrategyTest extends AbstractAutoEditTest {
	private HashMap<String, String> fOptions;
	protected ICProject fCProject;
	private DoxygenPreferences doxygenPreferences;
	private IPreferenceMetadataStore workspaceStorage;
	private DoxygenMetadata doxygenMetadata;

	/**
	 * @param name
	 */
	public DoxygenCCommentAutoEditStrategyTest(String name) {
		super(name);
	}

	public static Test suite() {
		return suite(DoxygenCCommentAutoEditStrategyTest.class);
	}

	@Override
	protected void setUp() throws Exception {
		super.setUp();
		fOptions = CCorePlugin.getOptions();
		fCProject = CProjectHelper.createCCProject("test" + System.currentTimeMillis(), null);
		DoxygenPreferences doxygenPreferences = EclipseContextFactory
				.getServiceContext(CCorePlugin.getDefault().getBundle().getBundleContext())
				.get(DoxygenPreferences.class);
		doxygenMetadata = doxygenPreferences.metadata();
		workspaceStorage = doxygenPreferences.workspaceStorage();
		doxygenMetadata.booleanOptions().forEach(o -> workspaceStorage.save(o.defaultValue(), o));
	}

	/*
	 * @see junit.framework.TestCase#tearDown()
	 */
	@Override
	protected void tearDown() throws Exception {
		CCorePlugin.setOptions(fOptions);
		CProjectHelper.delete(fCProject);
		super.tearDown();
	}

	private AutoEditTester createAutoEditTester() {
		CTextTools textTools = CUIPlugin.getDefault().getTextTools();
		IDocument doc = new Document();
		textTools.setupCDocument(doc);
		AutoEditTester tester = new AutoEditTester(doc, ICPartitions.C_PARTITIONING);

		tester.setAutoEditStrategy(IDocument.DEFAULT_CONTENT_TYPE,
				new CAutoIndentStrategy(ICPartitions.C_PARTITIONING, null));
		tester.setAutoEditStrategy(ICPartitions.C_MULTI_LINE_COMMENT, new DefaultMultilineCommentAutoEditStrategy());
		tester.setAutoEditStrategy(ICPartitions.C_PREPROCESSOR,
				new CAutoIndentStrategy(ICPartitions.C_PARTITIONING, null));
		return tester;
	}

	private static final String[] testAutoDocCommentContent1_data = new String[] { //
			"""
					 /**X
					  void foo() {}
					""", //
			"""
					 /**
					  * X
					  */
					  void foo() {}
					""" };

	public void testAutoDocCommentContent1() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent2_data = new String[] { //
			"""
					 /**   X
					  void foo() {}
					""", //
			"""
					 /**  \s
					  * X
					  */
					  void foo() {}
					""" };

	public void testAutoDocCommentContent2() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent3_data = new String[] { //
			"""
					 /**X
					  int foo_bar() {}
					""", //
			"""
					 /**
					  * X
					  * @return
					  */
					  int foo_bar() {}
					""" };

	public void testAutoDocCommentContent3() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent4_data = new String[] { //
			"""
					 /**   X
					  int foo_bar() {}
					""", //
			"""
					 /**  \s
					  * X
					  * @return
					  */
					  int foo_bar() {}
					""" };

	public void testAutoDocCommentContent4() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent5_data = new String[] { //
			"""
					 /**X
					  *
					  */
					  int foo_bar() {}
					""", //
			"""
					 /**
					  * X
					  *
					  */
					  int foo_bar() {}
					""" };

	public void testAutoDocCommentContent5() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent6_data = new String[] { //
			"""
					 /**X
					  void foo_bar(int x) {}
					""", //
			"""
					 /**
					  * X
					  * @param x
					  */
					  void foo_bar(int x) {}
					""" };

	public void testAutoDocCommentContent6() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent7_data = new String[] { //
			"""
					 class A {}; class B {};
					 /**X
					  C* bar_baz(A a, B b, int c) {}
					""", //
			"""
					 class A {}; class B {};
					 /**
					  * X
					  * @param a
					  * @param b
					  * @param c
					  * @return
					  */
					  C* bar_baz(A a, B b, int c) {}
					""" };

	public void testAutoDocCommentContent7() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent8_data = new String[] { //
			"""
					 /**
					  * namespace
					  */
					 namespace NS {
					 class A {
					    private:
					    /*
					     * TODO
					     */
					    /*!
					     * class
					     */
					    class B {
					       public:
					       /**
					        *
					        */
					        void foo() {}
					        /*!X
					        A bar(A as[], B bs[]) {}
					    };
					 };
					 }
					""", //
			"""
					 /**
					  * namespace
					  */
					 namespace NS {
					 class A {
					    private:
					    /*
					     * TODO
					     */
					    /*!
					     * class
					     */
					    class B {
					       public:
					       /**
					        *
					        */
					        void foo() {}
					        /*!
					         * X
					         * @param as
					         * @param bs
					         * @return
					         */
					        A bar(A as[], B bs[]) {}
					    };
					 };
					 }
					""" };

	public void testAutoDocCommentContent8() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent9_data = new String[] { //
			"""
					 void foo_bar(int x)
					 /**X
					 {}
					""", //
			"""
					 void foo_bar(int x)
					 /**
					  * X
					  * @param x
					  */
					 {}
					""" };

	public void testAutoDocCommentContent9() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent9b_data = new String[] { //
			"""
					 /**
					  *
					  */
					 void foo_bar(int x)
					 /**X
					 {}
					""", //
			"""
					 /**
					  *
					  */
					 void foo_bar(int x)
					 /**
					  * X
					  * @param x
					  */
					 {}
					""" };

	public void testAutoDocCommentContent9b() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent9c_data = new String[] { //
			"""
					 void foo_bar(int x)
					 {
					   /**X
					 }
					""", //
			"""
					 void foo_bar(int x)
					 {
					   /**
					    * X
					    */
					 }
					""" };

	public void testAutoDocCommentContent9c() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] _testAutoDocCommentContent10_data = new String[] { //
			"""
					 void foo_bar(int x)
					 {
					 /**X
					 }
					""", //
			"""
					 void foo_bar(int x)
					 {
					 /**
					  * X
					  * @param x
					  */
					 }
					""" };

	public void _testAutoDocCommentContent10() throws CoreException {
		assertAutoEditBehaviour();
		// TODO - desired behaviour when there is a comment preceding the declaration
		// or when there is a comment after the signature but before the brace, both need defining
	}

	private static final String[] testAutoDocCommentContent11_data = new String[] { //
			"""
					 /*!X
					 enum A { B, C };
					""", //
			"""
					 /*!
					  * X
					  */
					 enum A { B, C };
					""" };

	public void testAutoDocCommentContent11() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent13_data = new String[] { //
			"""
					 /**X
					 enum A { B,
					     C };
					""", //
			"""
					 /**
					  * X
					  */
					 enum A { B,/**< B */
					     C };   /**< C */
					""" };

	public void testAutoDocCommentContent13() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent14_data = new String[] { //
			"""
					 /**X
					 enum A { B,
					     C };//!< C
					""", //
			"""
					 /**
					  * X
					  */
					 enum A { B,/**< B */
					     C };//!< C
					""" };

	public void testAutoDocCommentContent14() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent15_data = new String[] { //
			"""
					 /**X
					 enum A { B,//!< B
					     C };
					""", //
			"""
					 /**
					  * X
					  */
					 enum A { B,//!< B
					     C };/**< C */
					""" };

	public void testAutoDocCommentContent15() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] _testAutoDocCommentContent16_data = new String[] { //
			"""
					 /**X
					 enum A { B,
					 		C };
					""", //
			"""
					 /**
					  * X
					  */
					 enum A { B,//!< B
					 		C };  //!< C
					""" };

	public void _testAutoDocCommentContent16() throws CoreException {
		/*
		 * Indenting in the presence of tabs is not handled at the moment.
		 */
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent17_data = new String[] { //
			"""
						#define STATIC static

						class D {
						public:
					      /**X
					      STATIC void D::foo(int x) {

					      }
						};
					""", //
			"""
						#define STATIC static

						class D {
						public:
					      /**
					       * X
					       * @param x
					       */
					      STATIC void D::foo(int x) {

					      }
						};
					""" };

	public void testAutoDocCommentContent17() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent18_data = new String[] { //
			"""
					 class D {
						 public:
					       /**X
							 virtual void foo(D x) = 0;
					 };
					""", //
			"""
					 class D {
						 public:
					       /**
					        * X
					        * @param x
					        */
							 virtual void foo(D x) = 0;
					 };
					""" };

	public void testAutoDocCommentContent18() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent19_data = new String[] { //
			"""
					 class D {
						 public:
					       /**X
							 virtual void foo(D x);
					 };
					""", //
			"""
					 class D {
						 public:
					       /**
					        * X
					        * @param x
					        */
							 virtual void foo(D x);
					 };
					""" };

	public void testAutoDocCommentContent19() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent20_data = new String[] { //
			"""
						class A {};
					  /**X
						A baz;
					""", //
			"""
						class A {};
					  /**
					   * X
					   */
						A baz;
					""" };

	public void testAutoDocCommentContent20() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent21_238852_a_data = new String[] { //
			"""
					  /**X
						void foo(void) {}
					""", //
			"""
					  /**
					   * X
					   */
						void foo(void) {}
					""" };

	public void testAutoDocCommentContent21_238852_a() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent21_238852_b_data = new String[] { //
			"""
					  /**X
						void foo(void* x) {}
					""", //
			"""
					  /**
					   * X
					   * @param x
					   */
						void foo(void* x) {}
					""" };

	public void testAutoDocCommentContent21_238852_b() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent21_238852_c_data = new String[] { //
			"""
					  /**X
						void foo(void (*fp)()) {}
					""", //
			"""
					  /**
					   * X
					   * @param fp
					   */
						void foo(void (*fp)()) {}
					""" };

	public void testAutoDocCommentContent21_238852_c() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent21_238852_d_data = new String[] { //
			"""
					  /**X
						void foo(void vs[]) {}
					""", //
			"""
					  /**
					   * X
					   * @param vs
					   */
						void foo(void vs[]) {}
					""" };

	public void testAutoDocCommentContent21_238852_d() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent22_data = new String[] { //
			"""
					 /*!X
					 enum A { B,
					     C };
					""", //
			"""
					 /*!
					  * X
					  */
					 enum A { B,/*!< B */
					     C };   /*!< C */
					""" };

	public void testAutoDocCommentContent22() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent23_data = new String[] { //
			"""
					 /*!X
					 enum A { B,
					     C };//!< C
					""", //
			"""
					 /*!
					  * X
					  */
					 enum A { B,/*!< B */
					     C };//!< C
					""" };

	public void testAutoDocCommentContent23() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent24_data = new String[] { //
			"""
					 /*!X
					 enum A { B,//!< B
					     C };
					""", //
			"""
					 /*!
					  * X
					  */
					 enum A { B,//!< B
					     C };/*!< C */
					""" };

	public void testAutoDocCommentContent24() throws CoreException {
		assertAutoEditBehaviour();
	}

	/** Declarations **/

	private static final String[] testAutoDocCommentContent3_Dec_data = new String[] { //
			"""
					 /**X
					  int foo_bar();
					""", //
			"""
					 /**
					  * X
					  * @return
					  */
					  int foo_bar();
					""" };

	public void testAutoDocCommentContent3_Dec() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent4_Dec_data = new String[] { //
			"""
					 /**   X
					  int foo_bar();
					""", //
			"""
					 /**  \s
					  * X
					  * @return
					  */
					  int foo_bar();
					""" };

	public void testAutoDocCommentContent4_Dec() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent5_Dec_data = new String[] { //
			"""
					 /**X
					  *
					  */
					  int foo_bar();
					""", //
			"""
					 /**
					  * X
					  *
					  */
					  int foo_bar();
					""" };

	public void testAutoDocCommentContent5_Dec() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent6_Dec_data = new String[] { //
			"""
					 /**X
					  void foo_bar(int x);
					""", //
			"""
					 /**
					  * X
					  * @param x
					  */
					  void foo_bar(int x);
					""" };

	public void testAutoDocCommentContent6_Dec() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent7_Dec_data = new String[] { //
			"""
					 class A {}; class B {};
					 /**X
					  C* bar_baz(A a, B b, int c);
					""", //
			"""
					 class A {}; class B {};
					 /**
					  * X
					  * @param a
					  * @param b
					  * @param c
					  * @return
					  */
					  C* bar_baz(A a, B b, int c);
					""" };

	public void testAutoDocCommentContent7_Dec() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentContent17_Dec_data = new String[] { //
			"""
						#define STATIC static

						class D {
						public:
					      /**X
					      STATIC void D::foo(int x);
						};
					""", //
			"""
						#define STATIC static

						class D {
						public:
					      /**
					       * X
					       * @param x
					       */
					      STATIC void D::foo(int x);
						};
					""" };

	public void testAutoDocCommentContent17_Dec() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentExternC1_data = new String[] { //
			"""
						/**X
						extern "C" void foo(int x);
					""", //
			"""
						/**
						 * X
						 * @param x
						 */
						extern "C" void foo(int x);
					""" };

	public void testAutoDocCommentExternC1() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentExternC2_data = new String[] { //
			"""
						/**X
						extern "C" {
						void foo(int x);
						}
					""", //
			"""
						/**
						 * X
						 */
						extern "C" {
						void foo(int x);
						}
					""" };

	public void testAutoDocCommentExternC2() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentExternC3_data = new String[] { //
			"""
						extern "C" {
						/**X
						void foo(int x);
						}
					""", //
			"""
						extern "C" {
						/**
						 * X
						 * @param x
						 */
						void foo(int x);
						}
					""" };

	public void testAutoDocCommentExternC3() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentConstructor1_data = new String[] { //
			"""
					 class Test {
					 public:
					 /**X
					 Test();
					 };
					""", //
			"""
					 class Test {
					 public:
					 /**
					  * X
					  */
					 Test();
					 };
					""" };

	public void testAutoDocCommentConstructor1() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentConstructor2_data = new String[] { //
			"""
					 class Test {
					 public:
					 /**X
					 Test(int x);
					 };
					""", //
			"""
					 class Test {
					 public:
					 /**
					  * X
					  * @param x
					  */
					 Test(int x);
					 };
					""" };

	public void testAutoDocCommentConstructor2() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentDestructor_data = new String[] { //
			"""
					 class Test {
					 public:
					 /**X
					 ~Test();
					 };
					""", //
			"""
					 class Test {
					 public:
					 /**
					  * X
					  */
					 ~Test();
					 };
					""" };

	public void testAutoDocCommentDestructor() throws CoreException {
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentBrief_data = new String[] { //
			"""
					/**X
					void foo() {}
					""", //
			"""
					/**
					 * X@brief\s
					 *\s
					 */
					void foo() {}
					""" };

	public void testAutoDocCommentBrief() throws CoreException {
		workspaceStorage.save(true, doxygenMetadata.useBriefTagOption());
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentBriefNoNewLine_data = new String[] { //
			"""
					/**X
					void foo() {}
					""", //
			"""
					/**
					 * X@brief\s
					 */
					void foo() {}
					""" };

	public void testAutoDocCommentBriefNoNewLine() throws CoreException {
		workspaceStorage.save(true, doxygenMetadata.useBriefTagOption());
		workspaceStorage.save(false, doxygenMetadata.newLineAfterBriefOption());
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentStructured_data = new String[] { //
			"""
					/**X
					void foo() {}
					""", //
			"""
					/**
					 * X@fn void foo()
					 */
					void foo() {}
					""" };

	public void testAutoDocCommentStructured() throws CoreException {
		workspaceStorage.save(true, doxygenMetadata.useStructuralCommandsOption());
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentNoJavadoc_data = new String[] { //
			"""
					/**X
					void foo() {}
					""", //
			"""
					/**
					 * X\\brief\s
					 *\s
					 */
					void foo() {}
					""" };

	public void testAutoDocCommentNoJavadoc() throws CoreException {
		workspaceStorage.save(true, doxygenMetadata.useBriefTagOption());
		workspaceStorage.save(false, doxygenMetadata.useJavadocStyleOption());
		assertAutoEditBehaviour();
	}

	private static final String[] testAutoDocCommentPrePostTags_data = new String[] { //
			"""
					/**X
					void foo() {}
					""", //
			"""
					/**
					 * X@brief\s
					 *\s
					 * @pre\s
					 * @post\s
					 */
					void foo() {}
					""" };

	public void testAutoDocCommentPrePostTags() throws CoreException {
		workspaceStorage.save(true, doxygenMetadata.useBriefTagOption());
		workspaceStorage.save(true, doxygenMetadata.usePrePostTagOption());
		assertAutoEditBehaviour();
	}

	private static final String[] testTemplateParameters_Bug562368_data = new String[] { //
			"""
					/**X
					template<class T>
					T foo() {}
					""", //
			"""
					/**
					 * X
					 * @tparam T
					 * @return
					 */
					template<class T>
					T foo() {}
					""" };

	public void testTemplateParameters_Bug562368() throws CoreException {
		assertAutoEditBehaviour();
	}

	protected void assertAutoEditBehaviour() throws CoreException {
		CTextTools textTools = CUIPlugin.getDefault().getTextTools();
		final IDocument doc = new Document();
		textTools.setupCDocument(doc);

		CharSequence[] raw = getTestContents();
		String init = raw[0].toString(), expected = raw[1].toString();

		int caretInit = init.indexOf('X');
		init = init.replaceFirst("X", "");

		int caretExpected = expected.indexOf('X');
		expected = expected.replaceFirst("X", "");

		DoxygenMultilineAutoEditStrategy ds = new DoxygenMultilineAutoEditStrategy() {
			@Override
			public ITranslationUnit getTranslationUnitForActiveEditor() {
				final IFile file = fCProject.getProject().getFile("testContent.cpp");
				try {
					TestSourceReader.createFile(fCProject.getProject(), "testContent.cpp", doc.get());
					String id = CoreModel.getRegistedContentTypeId(file.getProject(), file.getName());
					return new TranslationUnit(fCProject, file, id);
				} catch (CoreException ce) {
					assertTrue("Could not get test content AST", false);
					return null;
				}
			}
		};

		doc.set(init);
		int caretActual = -1;
		try {
			TestDocumentCommand dc = new TestDocumentCommand(caretInit, 0, "\n");
			ds.customizeDocumentCommand(doc, dc);
			caretActual = dc.exec(doc);
		} catch (BadLocationException ble) {
			fail(ble.getMessage());
		}
		String actual = doc.get();
		assertEquals(expected, actual);
		assertEquals(caretExpected, caretActual);
	}
}
