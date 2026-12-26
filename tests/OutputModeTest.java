package com.xoman9.aaudioswitch;
public final class OutputModeTest {
 static int n;
 static void test(String m, boolean bt, boolean sp, boolean ext, boolean expected) {
  n++; if(OutputMode.shouldGate(m,bt,sp,ext)!=expected) throw new AssertionError(m+" "+bt+" "+sp+" "+ext);
 }
 public static void main(String[] args){
  test(null,true,true,false,false);
  test("bad",true,true,false,false);
  test(OutputMode.CAR,true,true,false,false);
  test(OutputMode.CAR,false,true,false,false);
  test(OutputMode.BLUETOOTH,true,true,false,true);
  test(OutputMode.BLUETOOTH,false,true,false,false);
  test(OutputMode.AUTO,true,true,true,true);
  test(OutputMode.AUTO,false,true,false,false);
  test(OutputMode.SPEAKER,false,true,false,true);
  test(OutputMode.SPEAKER,true,true,false,false);
  test(OutputMode.SPEAKER,false,true,true,false);
  test(OutputMode.SPEAKER,false,false,false,false);
  System.out.println("PASS: "+n+" output-mode checks");
 }
}
