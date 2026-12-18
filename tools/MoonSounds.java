import java.nio.*;
import java.nio.file.*;
import java.util.Random;
import static java.lang.Math.*;

// java tools/MoonSounds.java
// AI-assisted: render short pitch envelopes for game events.
class MoonSounds {
    static final int RATE=22050;
    static final Random rand=new Random(14);
    static void write(String name, double length, double... notes) throws Exception {
        double[] mix=new double[(int)(RATE*length)];
        // Each note: start, duration, initial Hz, final Hz, volume.
        for(int n=0;n<notes.length;n+=5) {
            double phase=0;
            int offset=(int)(RATE*notes[n]);
            for(int i=0; i<RATE*notes[n+1] && offset+i<mix.length; i++) {
                double t=i/(double)RATE, u=t/notes[n+1];
                double f=notes[n+2]+(notes[n+3]-notes[n+2])*u;
                phase+=2*PI*f/RATE;
                double wave=.75*sin(phase)+.17*sin(phase*2)+.08*sin(phase*3);
                if(name.equals("crumble")) wave=.6*wave+.4*(rand.nextDouble()*2-1);
                mix[offset+i]+=wave*notes[n+4]*min(1,t*250)*pow(1-u,1.4);
            }
        }
        ByteBuffer b=ByteBuffer.allocate(44+mix.length*2).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes()).putInt(b.capacity()-8).put("WAVEfmt ".getBytes()).putInt(16);
        b.putShort((short)1).putShort((short)1).putInt(RATE).putInt(RATE*2).putShort((short)2).putShort((short)16);
        b.put("data".getBytes()).putInt(2*mix.length);
        for(double v:mix) b.putShort((short)(v*29000));
        Files.write(Path.of("app/src/main/res/raw/"+name+".wav"),b.array());
    }
    public static void main(String[] args) throws Exception {
        write("hop",.15,0,.15,345,820,.53);
        write("pickup",.32,0,.15,988,988,.6, .068,.25,1319,1319,.55);
        write("spring",.4,0,.24,155,1180,.78, .12,.27,430,1490,.45);
        write("crumble",.23,0,.12,230,80,.48, .08,.15,150,50,.38);
        write("rescue",.62,0,.2,523,523,.62, .08,.2,659,659,.62, .16,.2,784,784,.62, .24,.37,1047,1047,.62);
        write("game_over",.96,0,.24,659,623,.64, .15,.26,523,497,.64, .31,.24,392,370,.64, .48,.47,262,196,.73);
    }
}
