package org.eclipse.cdt.core.parser.tests.ast2;

import static org.eclipse.cdt.core.parser.ParserLanguage.CPP;
import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.IOException;

import org.eclipse.cdt.core.dom.ast.IASTTranslationUnit;
import org.eclipse.cdt.internal.core.dom.parser.cpp.CPPFunction;
import org.eclipse.cdt.internal.core.dom.parser.cpp.CPPFunctionInstance;
import org.eclipse.cdt.internal.core.dom.parser.cpp.CPPFunctionTemplate;
import org.eclipse.cdt.internal.core.parser.ParserException;
import org.junit.jupiter.api.Test;

public class AST2TemplateLValueRValueTests extends AST2CPPTestBase {

	private static final String test_lvalue_rvalue_caller_templateLvalue_templateRvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

				template<class C> void demo(C &cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testLValue()
				{
				  clazz c;
				  demo(c);
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_lvalue_rvalue_caller_templateLvalue_templateRvalue_function() throws Exception {
		parseAndCheckBindings();
		BindingAssertionHelper helper = getAssertionHelper();
		CPPFunctionTemplate targetLvalue = helper.assertNonProblem("demo(C &cont)", "demo");
		CPPFunctionTemplate targetRvalue = helper.assertNonProblem("demo(C &&cont)", "demo");
		CPPFunctionInstance actualTargetLvalue = helper.assertNonProblem("demo(c)", "demo");
		CPPFunctionInstance actualTargetRvalue = helper.assertNonProblem("demo(getClazz())", "demo");
		assertEquals(targetLvalue, actualTargetLvalue.getTemplateDefinition());
		assertEquals(targetRvalue, actualTargetRvalue.getTemplateDefinition());
	}

	private static final String test_lvalueTypedef_rvalueTypedef_caller_templateLvalue_templateRvalue_function_data = """
				class clazz {
				};

				typedef clazz clazzz;

				template<class C> void demo(C &&cont)
				{
				}

				template<class C> void demo(C &cont)
				{
				}

				clazz getClazz()
				{
				  clazzz c;
				  return c;
				}

				void testLValue()
				{
			    clazzz c;
				  demo(c);
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_lvalueTypedef_rvalueTypedef_caller_templateLvalue_templateRvalue_function() throws Exception {
		parseAndCheckBindings();

		BindingAssertionHelper helper = getAssertionHelper();
		CPPFunctionTemplate targetLvalue = helper.assertNonProblem("demo(C &cont)", "demo");
		CPPFunctionTemplate targetRvalue = helper.assertNonProblem("demo(C &&cont)", "demo");
		CPPFunctionInstance actualTargetLvalue = helper.assertNonProblem("demo(c)", "demo");
		CPPFunctionInstance actualTargetRvalue = helper.assertNonProblem("demo(getClazz())", "demo");
		assertEquals(targetLvalue, actualTargetLvalue.getTemplateDefinition());
		assertEquals(targetRvalue, actualTargetRvalue.getTemplateDefinition());
	}

	private static final String test_lvalueTypedefRef_rvalueTypedefRef_caller_templateLvalue_templateRvalue_function_data = """
				class clazz {
				};

				template <class C>
				using Ref = C&;

				template<class C> void demo(C &&cont)
				{
				}

				template<class C> void demo(Ref<C> cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testLValue()
				{
				  clazz c;
				  demo(c);
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_lvalueTypedefRef_rvalueTypedefRef_caller_templateLvalue_templateRvalue_function()
			throws Exception {
		parseAndCheckBindings();

		BindingAssertionHelper helper = getAssertionHelper();
		CPPFunctionTemplate targetLvalue = helper.assertNonProblem("demo(Ref<C> cont)", "demo");
		CPPFunctionTemplate targetRvalue = helper.assertNonProblem("demo(C &&cont)", "demo");
		CPPFunctionInstance actualTargetLvalue = helper.assertNonProblem("demo(c)", "demo");
		CPPFunctionInstance actualTargetRvalue = helper.assertNonProblem("demo(getClazz())", "demo");
		assertEquals(targetLvalue, actualTargetLvalue.getTemplateDefinition());
		assertEquals(targetRvalue, actualTargetRvalue.getTemplateDefinition());
	}

	private static final String test_lvalueTypedefRef_rvalueTypedefRef_caller_templateTpedefLvalue_templateRvalue_function_data = """
				class clazz {
				};

				typedef clazz & clazzRef;

				template<class C> void demo(C &&cont)
				{
				}

				template<class C> void demo(clazzRef cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testLValue()
				{
				  clazz c;
				  demo<clazz>(c);
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_lvalueTypedefRef_rvalueTypedefRef_caller_templateTpedefLvalue_templateRvalue_function()
			throws Exception {
		parseAndCheckBindings();

		BindingAssertionHelper helper = getAssertionHelper();
		CPPFunctionTemplate targetLvalue = helper.assertNonProblem("demo(clazzRef cont)", "demo");
		CPPFunctionTemplate targetRvalue = helper.assertNonProblem("demo(C &&cont)", "demo");
		CPPFunctionTemplate actualTargetLvalue = helper.assertNonProblem("demo<clazz>(c)", "demo");
		CPPFunctionInstance actualTargetRvalue = helper.assertNonProblem("demo(getClazz())", "demo");
		assertEquals(targetLvalue, actualTargetLvalue);
		assertEquals(targetRvalue, actualTargetRvalue.getTemplateDefinition());
	}

	private static final String test_lvalue_rvalue_caller_templateLvalue_templateRvalue_lvalue_function_data = """
				template<class C> void demo(C &&cont)
				{
				}

				template<class C> void demo(C &cont)
				{
				}

				void demo(int &&cont)
				{
				}

				void demo(int &cont)
				{
				}

				int main()
				{
				  int c;
				  demo(c);
				}
			""";

	@Test
	public void test_lvalue_rvalue_caller_templateLvalue_templateRvalue_lvalue_function() throws Exception {
		parseAndCheckBindings();

		BindingAssertionHelper helper = getAssertionHelper();
		CPPFunction intendedTarget = helper.assertNonProblem("demo(int &cont)", "demo");
		CPPFunction actualTarget = helper.assertNonProblem("demo(c)", "demo");
		assertEquals(intendedTarget, actualTarget);
	}

	private static final String test_lvalue_caller_rvalue_function_data = """
				class clazz {
				};

				void demo(clazz &&cont)
				{
				}

				void testLValue()
				{
				  clazz c;
				  demo(c);
				}
			""";

	@Test
	public void test_lvalue_caller_rvalue_function() throws Exception {
		parseAndCheckBindingsForOneProblem();
	}

	private static final String test_lvalue_caller_lvalue_function_data = """
				class clazz {
				};

				void demo(clazz &cont)
				{
				}

				void testLValue()
				{
				  clazz c;
				  demo(c);
				}
			""";

	@Test
	public void test_lvalue_caller_lvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_rvalue_caller_lvalue_rvalue_function_data = """
				class clazz {
				};

				void demo(clazz &&cont)
				{
				}

				void demo(clazz &cont)
				{
				}


				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_lvalue_rvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_lvalue_caller_templateRvalue_lvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

				void demo(clazz &cont)
				{
				}

				void testLValue()
				{
				  clazz c;
				  demo(c);
				}
			""";

	@Test
	public void test_lvalue_caller_templateRvalue_lvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_rvalue_caller_templateRvalue_lvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

				void demo(clazz &cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_templateRvalue_lvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_rvalue_caller_lvalue_function_data = """
				class clazz {
				};

				void demo(clazz &cont)
				{
				}
				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_lvalue_function() throws Exception {
		parseAndCheckBindingsForOneProblem();
	}

	private static final String test_rvalue_caller_rvalue_function_data = """
				class clazz {
				};

				void demo(clazz &&cont)
				{
				}
				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_rvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_rvalue_caller_templateLvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}
				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_templateLvalue_function() throws Exception {
		parseAndCheckBindingsForOneProblem();
	}

	private static final String test_rvalue_caller_templateRvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_templateRvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedRvalue_caller__templateRvalue_lvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo<clazz>(getClazz());
				}
			""";

	@Test
	public void test_templatedRvalue_caller__templateRvalue_lvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedLvalue_caller__templateRvalue_lvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

			  void demo(clazz &cont) {
			  }

				void testLValue()
				{
			    clazz c;
				  demo<clazz>(c);
				}
			""";

	@Test
	public void test_templatedLvalue_caller__templateRvalue_lvalue_function() throws Exception {
		parseAndCheckBindingsForProblem();
	}

	private static final String test_lvalue_caller_templateLvalue_lvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

			  void demo(clazz &cont) {
			  }

				void testLValue()
				{
			    clazz c;
				  demo(c);
				}
			""";

	@Test
	public void test_lvalue_caller_templateLvalue_lvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_rvalue_caller_templateLvalue_lvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

			  void demo(clazz &cont) {
			  }

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_templateLvalue_lvalue_function() throws Exception {
		parseAndCheckBindingsForOneProblem();
	}

	private static final String test_templatedRvalue_caller_templatedLValue_lvalAST2TemplateRValueRValueTestsue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

			  void demo(clazz &cont) {
			  }

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo<clazz>(getClazz());
				}
			""";

	@Test
	public void test_templatedRvalue_caller_templatedLValue_lvalAST2TemplateRValueRValueTestsue_function()
			throws Exception {
		parseAndCheckBindingsForProblem();
	}

	private static final String test_templatedLvalue_caller_templatedLValue_lvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

			  void demo(clazz &cont) {
			  }

				void testRValue()
				{
			    clazz c;
				  demo<clazz>(c);
				}
			""";

	@Test
	public void test_templatedLvalue_caller_templatedLValue_lvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_lvalue_caller_templatedRvalue_rvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

			  void demo(clazz &&cont) {
			  }

				void testLValue()
				{
			    clazz c;
				  demo(c);
				}
			""";

	@Test
	public void test_lvalue_caller_templatedRvalue_rvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_rvalue_caller_templatedRvalue_rvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

			  void demo(clazz &&cont) {
			  }

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_templatedRvalue_rvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedRvalue_caller_templatedRvalue_rvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

			  void demo(clazz &&cont) {
			  }

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo<clazz>(getClazz());
				}
			""";

	@Test
	public void test_templatedRvalue_caller_templatedRvalue_rvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedLvalue_caller_templatedRvalue_rvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

			  void demo(clazz &&cont) {
			  }

				void testLValue()
				{
			    clazz c;
				  demo<clazz>(c);
				}
			""";

	@Test
	public void test_templatedLvalue_caller_templatedRvalue_rvalue_function() throws Exception {
		parseAndCheckBindingsForProblem();
	}

	private static final String test_lvalue_caller_templatedLvalue_rvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

			  void demo(clazz &&cont) {
			  }

				void testLValue()
				{
			    clazz c;
				  demo(c);
				}
			""";

	@Test
	public void test_lvalue_caller_templatedLvalue_rvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_rvalue_caller_templatedLvalue_rvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

			  void demo(clazz &&cont) {
			  }

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_templatedLvalue_rvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedRvalue_caller_templatedLvalue_rvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

			  void demo(clazz &&cont) {
			  }

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo<clazz>(getClazz());
				}
			""";

	@Test
	public void test_templatedRvalue_caller_templatedLvalue_rvalue_function() throws Exception {
		parseAndCheckBindingsForProblem();
	}

	private static final String test_templatedLvalue_caller_templatedLvalue_rvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

			  void demo(clazz &&cont) {
			  }

				void testRValue()
				{
			    clazz c;
				  demo<clazz>(c);
				}
			""";

	@Test
	public void test_templatedLvalue_caller_templatedLvalue_rvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_lvalue_caller_templatedLvalue_templatedRvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

				template<class C> void demo(C &&cont)
				{
				}

				void testLValue()
				{
			    clazz c;
				  demo(c);
				}
			""";

	@Test
	public void test_lvalue_caller_templatedLvalue_templatedRvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_rvalue_caller_templatedLvalue_templatedRvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

				template<class C> void demo(C &&cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo(getClazz());
				}
			""";

	@Test
	public void test_rvalue_caller_templatedLvalue_templatedRvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedRvalue_caller_templatedLvalue_templatedRvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

				template<class C> void demo(C &&cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo<clazz>(getClazz());
				}
			""";

	@Test
	public void test_templatedRvalue_caller_templatedLvalue_templatedRvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedLvalue_caller_templatedLvalue_templatedRvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

				template<class C> void demo(C &&cont)
				{
				}

				void testLValue()
				{
			    clazz c;
				  demo<clazz>(c);
				}
			""";

	@Test
	public void test_templatedLvalue_caller_templatedLvalue_templatedRvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedRvalue_caller_templatedLvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo<clazz>(getClazz());
				}
			""";

	@Test
	public void test_templatedRvalue_caller_templatedLvalue_function() throws Exception {
		parseAndCheckBindingsForProblem();
	}

	private static final String test_templatedRvalue_caller_templatedRvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

				clazz getClazz()
				{
				  clazz c;
				  return c;
				}

				void testRValue()
				{
				  demo<clazz>(getClazz());
				}
			""";

	@Test
	public void test_templatedRvalue_caller_templatedRvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedLvalue_caller_templatedLvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &cont)
				{
				}

				void testLValue()
				{
			    clazz c;
				  demo<clazz>(c);
				}
			""";

	@Test
	public void test_templatedLvalue_caller_templatedLvalue_function() throws Exception {
		parseAndCheckBindings();
	}

	private static final String test_templatedLvalue_caller_templatedRvalue_function_data = """
				class clazz {
				};

				template<class C> void demo(C &&cont)
				{
				}

				void testLValue()
				{
			    clazz c;
				  demo<clazz>(c);
				}
			""";

	@Test
	public void test_templatedLvalue_caller_templatedRvalue_function() throws Exception {
		parseAndCheckBindingsForProblem();
	}

	private void parseAndCheckBindingsForOneProblem() throws IOException, ParserException {
		final String code = getAboveComment();
		IASTTranslationUnit tu = parse(code, CPP, ScannerKind.GNU, false);
		NameCollector nc = new NameCollector();
		tu.accept(nc);
		assertProblemBindings(nc, 1);
	}

	private void parseAndCheckBindingsForProblem() throws IOException, ParserException {
		final String code = getAboveComment();
		IASTTranslationUnit tu = parse(code, CPP, ScannerKind.GNU, false);
		NameCollector nc = new NameCollector();
		tu.accept(nc);
		assertProblemBindings(nc);
	}
}
