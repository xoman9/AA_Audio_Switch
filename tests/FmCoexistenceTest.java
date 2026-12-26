package com.xoman9.aaudioswitch;
public class FmCoexistenceTest {
 public static void main(String[] args) {
 String loss="AUDIO_FOCUS_STATE_LOSS";
 String guidance="AUDIO_FOCUS_STATE_GAIN_TRANSIENT_GUIDANCE_ONLY";
 boolean[] a={
 FmCoexistence.inboundLoss(guidance,true,false),
 !FmCoexistence.inboundLoss(guidance,false,false),
 !FmCoexistence.inboundLoss(guidance,true,true),
 FmCoexistence.outboundGain(guidance,1),
 !FmCoexistence.outboundGain(guidance,3),
 !FmCoexistence.outboundGain("AUDIO_FOCUS_STATE_GAIN_MEDIA_ONLY",1),
 FmCoexistence.inboundLoss(loss,true,false),
 !FmCoexistence.inboundLoss(loss,false,false),
 !FmCoexistence.inboundLoss(loss,true,true),
 !FmCoexistence.inboundLoss("AUDIO_FOCUS_STATE_LOSS_TRANSIENT",true,false),
 !FmCoexistence.inboundLoss("AUDIO_FOCUS_STATE_LOSS_TRANSIENT_CAN_DUCK",true,false),
 FmCoexistence.outboundGain(loss,1),
 !FmCoexistence.outboundGain(loss,2),
 !FmCoexistence.outboundGain(loss,3),
 !FmCoexistence.outboundGain(loss,4),
 !FmCoexistence.outboundGain("AUDIO_FOCUS_STATE_GAIN",1),
 FmCoexistence.recentGrant(100,200),
 !FmCoexistence.recentGrant(-1,10),
 !FmCoexistence.recentGrant(100,2201),
 !FmCoexistence.recentGrant(100,90),
 FmCoexistence.protectedUsage(12,0),
 FmCoexistence.protectedUsage(16,0),
 FmCoexistence.protectedUsage(2,0),
 FmCoexistence.protectedUsage(1,1),
 !FmCoexistence.protectedUsage(1,2),
 !FmCoexistence.protectedUsage(14,0)
 };
 for(int i=0;i<a.length;i++)if(!a[i])throw new AssertionError(i);
 System.out.println("PASS: "+a.length+" FM coexistence checks");
 }
}
