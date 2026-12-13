// This class is automatically generated. Do not edit.
package io.runescript.plugin.lang.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiLanguageInjectionHost;

public interface RsStringLiteralContent extends PsiLanguageInjectionHost {

  @NotNull
  List<RsExpression> getExpressionList();

  @NotNull
  List<RsStringParameterRead> getStringParameterReadList();

}
