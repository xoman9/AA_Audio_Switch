package com.xoman9.aaudioswitch;
import java.util.Arrays;
public final class MixRulesTest {
    static void check(int expected, int flags, int type, Integer[] rules, Integer[] usages) {
        if (MixRules.classify(flags,type,Arrays.asList(rules),Arrays.asList(usages)) != expected)
            throw new AssertionError(Arrays.toString(usages));
    }
    public static void main(String[] args) {
        check(1,2,0,new Integer[]{1,1},new Integer[]{1,14});
        check(1,2,0,new Integer[]{1,1},new Integer[]{14,1});
        check(2,2,0,new Integer[]{1,1},new Integer[]{16,12});
        check(0,3,0,new Integer[]{1,1},new Integer[]{1,14});
        check(0,2,1,new Integer[]{1,1},new Integer[]{1,14});
        check(0,2,0,new Integer[]{1,4},new Integer[]{1,-1});
        check(0,2,0,new Integer[]{1,1,4},new Integer[]{1,14,-1});
        check(0,2,0,new Integer[]{1,1},new Integer[]{1,1});
        check(0,2,0,new Integer[]{1,1},new Integer[]{1,2});
        System.out.println("PASS: 9 mix classification checks");
    }
}
