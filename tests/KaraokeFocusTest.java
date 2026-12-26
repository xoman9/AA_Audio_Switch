package com.xoman9.aaudioswitch;
public final class KaraokeFocusTest {
    static int n;
    static void check(int uid,int usage,int content,int gain,boolean want) {
        n++; if(KaraokeFocus.shouldFilter(uid,10134,usage,content,gain)!=want) throw new AssertionError(n);
    }
    public static void main(String[] args){
        check(10408,1,2,1,true);
        check(10408,14,0,1,true);
        check(10134,1,2,1,false);
        check(1000,1,2,1,false);
        check(10408,12,1,1,false);
        check(10408,16,1,1,false);
        check(10408,2,1,1,false);
        check(10408,6,1,1,false);
        check(10408,1,1,1,false);
        check(10408,1,2,2,false);
        check(10408,1,2,3,false);
        check(10408,1,2,4,false);
        if(!OutputMode.shouldGate(OutputMode.KARAOKE,true,true,false)) throw new AssertionError();
        if(OutputMode.shouldGate(OutputMode.KARAOKE,false,true,false)) throw new AssertionError();
        System.out.println("PASS: 14 karaoke checks");
    }
}
