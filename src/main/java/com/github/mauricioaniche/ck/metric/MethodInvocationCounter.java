package com.github.mauricioaniche.ck.metric;

import com.github.mauricioaniche.ck.CKClassResult;
import com.github.mauricioaniche.ck.util.JDTUtils;
import org.eclipse.jdt.core.dom.MethodDeclaration;
import org.eclipse.jdt.core.dom.MethodInvocation;
import org.eclipse.jdt.core.dom.SuperMethodInvocation;

import java.util.Map;
import java.util.TreeMap;

public class MethodInvocationCounter implements CKASTVisitor, ClassLevelMetric {
    private final Map<String, Map<String, Long>> calls = new TreeMap<>();
    private String caller;

    @Override
    public void visit(MethodDeclaration node) {
        caller = (node.isConstructor() ? "new " : "") + JDTUtils.getMethodFullName(node);
    }

    @Override
    public void endVisit(MethodDeclaration node) {
        caller = null;
    }

    @Override
    public void visit(MethodInvocation node) {
        if (caller != null) count(JDTUtils.getQualifiedMethodFullName(node));
    }

    @Override
    public void visit(SuperMethodInvocation node) {
        if (caller != null) count(JDTUtils.getQualifiedMethodFullName(node));
    }

    private void count(String invoked) {
        calls.computeIfAbsent(caller, key -> new TreeMap<>()).merge(invoked, 1L, Long::sum);
    }

    @Override
    public void setResult(CKClassResult result) {
        result.setMethodInvocations(calls);
    }
}
