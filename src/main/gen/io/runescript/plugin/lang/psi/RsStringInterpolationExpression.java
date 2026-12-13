// This class is automatically generated. Do not edit.
package io.runescript.plugin.lang.psi;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.psi.PsiElement;

public interface RsStringInterpolationExpression extends RsExpression {

  @Nullable
  RsExpression getExpression();

  @Nullable
  RsStringParameterDeclaration getStringParameterDeclaration();

  @Nullable
  PsiElement getStringInterpolationEnd();

  @Nullable
  PsiElement getStringInterpolationStart();

  @Nullable
  PsiElement getStringParameterAssignStart();

  @Nullable
  PsiElement getStringParameterEqual();

}
