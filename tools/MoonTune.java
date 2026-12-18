import java.nio.*;
import java.nio.file.*;
import java.util.Random;
import static java.lang.Math.*;

// Run from the project root with java tools/MoonTune.java.
// 140 BPM, 32 bars. All voices are generated locally, without sample libraries.
// AI-assisted: synthesize the original looping soundtrack as PCM.
class MoonTune {
    static final int RATE = 22050, STEP = RATE*60/140/4;
    static final double[] mix = new double[STEP*16*32];
    static final Random noise = new Random(123);
    static double previous;
    static void play(int step, int note, double length, int voice, double gain) {
        double hz = 440 * pow(2,(note-69)/12.);
        int count = (int)(STEP*length);
        for (int i=0;i<count;i++) {
            double t=i/(double)RATE, p=t*hz, u=i/(double)count;
            double env=min(1,t*180)*min(1,(count-i)/480.);
            double n=noise.nextDouble()*2-1;
            double v=switch(voice) {
                case 0 -> (sin(2*PI*p)+.28*sin(4*PI*p)+.17*sin(6*PI*p))*(.62+.38*exp(-12*t));
                case 1 -> (1-4*abs(p%1-.5))*.9+.1*sin(4*PI*p);
                case 2 -> (sin(2*PI*p)+.3*sin(6*PI*p))*exp(-13*t);
                case 3 -> sin(2*PI*(54*t+3*(1-exp(-40*t))))*exp(-18*t);
                case 4 -> (.7*n+.3*sin(2*PI*186*t))*exp(-23*t);
                default -> (n-previous)*exp(-58*t);
            };
            previous=n;
            mix[(step*STEP+i)%mix.length]+=gain*v*env;
        }
    }
    public static void main(String[] args) throws Exception {
        int[][] chords={{48,52,55,59},{43,47,50,55},{45,48,52,55},{41,45,48,52},
                        {50,53,57,60},{48,52,55,60},{41,45,48,52},{43,47,50,53}};
        // Negative entries are rests. Zero extends the preceding eighth note.
        int[][] tune={{76,0,79,-1,81,79,76,72},{74,0,-1,71,74,79,0,-1},
            {72,76,81,0,79,0,76,-1},{77,0,76,72,69,0,-1,72},
            {74,77,81,-1,84,0,81,77},{79,0,76,0,72,-1,76,79},
            {81,79,77,0,76,72,0,-1},{74,0,71,74,79,0,-1,74},
            {84,0,83,79,-1,76,79,0},{83,0,79,74,71,74,-1,79},
            {81,0,84,0,83,81,79,76},{77,0,-1,81,79,77,76,72},
            {74,-1,77,81,84,81,0,-1},{79,76,72,0,-1,76,79,0},
            {77,81,84,0,81,77,74,-1},{71,74,79,0,77,74,71,0}};
        for(int b=0;b<32;b++){
            int[] c=chords[b%8], m=tune[b%16];
            int start=b*16;
            for(int j=0;j<8;j++){
                int pos=start+2*j;
                if(m[j]>0 && !(b>=16 && b<20 && j>=4)){
                    int k=j+1;
                    while(k<8 && m[k]==0) k++;
                    play(pos,m[j],(k-j)*2-.32,0,.24);
                    play(pos+3,m[j],1.4,2,.068);
                }
                play(pos+1,c[new int[]{0,2,1,3,2,1,3,2}[j]]+24,1.6,2,b>=16?.105:.074);
                play(pos,0,.65,5,j%2==0?.055:.10);
                if(j%2==0) play(pos,c[0]-12+(j==6?7:0),3.4,1,.29);
                if(j==0 || j==4 || (j==3 && b%2==1)) play(pos,0,1.75,3,.49);
                if(j==2 || j==6) play(pos,0,1.6,4,.255);
                if(j==7 && b%4==3) play(pos+1,0,.95,4,.16);
                if(j%2==1) for(int k=0;k<3;k++) play(pos,c[k]+12,1.55,2,.075);
            }
        }
        ByteBuffer buf=ByteBuffer.allocate(44+2*mix.length).order(ByteOrder.LITTLE_ENDIAN);
        buf.put("RIFF".getBytes()).putInt(buf.capacity()-8).put("WAVEfmt ".getBytes()).putInt(16);
        buf.putShort((short)1).putShort((short)1).putInt(RATE).putInt(2*RATE).putShort((short)2).putShort((short)16);
        buf.put("data".getBytes()).putInt(2*mix.length);
        for(double x:mix) buf.putShort((short)(30000*tanh(1.15*x)));
        Path path=Path.of("app/src/main/res/raw/moon_hop.wav");
        Files.createDirectories(path.getParent());
        Files.write(path,buf.array());
    }
}
