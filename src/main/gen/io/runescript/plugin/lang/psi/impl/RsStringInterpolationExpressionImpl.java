// This class is automatically generated. Do not edit.
package io.runescript.plugin.lang.psi.impl;

import java.util.List;
import org.jetbrains.annotations.*;
import com.intellij.lang.ASTNode;
import com.intellij.psi.PsiElement;
import com.intellij.psi.PsiElementVisitor;
import com.intellij.psi.util.PsiTreeUtil;
import static io.runescript.plugin.lang.psi.RsElementTypes.*;
import io.runescript.plugin.lang.psi.*;

public class RsStringInterpolationExpressionImpl extends RsExpressionImpl implements RsStringInterpolationExpression {

  public RsStringInterpolationExpressionImpl(@NotNull ASTNode node) {
    super(node);
  }

  @Override
  public void accept(@NotNull RsVisitor visitor) {
    visitor.visitStringInterpolationExpression(this);
  }

  @Override
  public void accept(@NotNull PsiElementVisitor visitor) {
    if (visitor instanceof RsVisitor) accept((RsVisitor)visitor);
    else super.accept(visitor);
  }

  @Override
  @Nullable
  public RsExpression getExpression() {
    return PsiTreeUtil.getChildOfType(this, RsExpression.class);
  }

  @Override
  @Nullable
  public RsStringParameterDeclaration getStringParameterDeclaration() {
    return PsiTreeUtil.getChildOfType(this, RsStringParameterDeclaration.class);
  }

  @Override
  @Nullable
  public PsiElement getStringInterpolationEnd() {
    return findChildByType(STRING_INTERPOLATION_END);
  }

  @Override
  @Nullable
  public PsiElement getStringInterpolationStart() {
    return findChildByType(STRING_INTERPOLATION_START);
  }

  @Override
  @Nullable
  public PsiElement getStringParameterAssignStart() {
    return findChildByType(STRING_PARAMETER_ASSIGN_START);
  }

  @Override
  @Nullable
  public PsiElement getStringParameterEqual() {
    return findChildByType(STRING_PARAMETER_EQUAL);
  }

}
