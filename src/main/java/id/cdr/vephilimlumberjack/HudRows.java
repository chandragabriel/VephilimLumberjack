package id.cdr.vephilimlumberjack;

/** RC10.2 hud_v2 bitmap font. Both rows occupy exactly 128 GUI pixels. */
final class HudRows {
    static final int WIDTH=128;
    private HudRows(){}
    static char advance(int pixels){
        if(pixels < -WIDTH || pixels > WIDTH)throw new IllegalArgumentException("Invalid HUD advance");
        return (char)(0xE300+pixels+WIDTH);
    }
    static int textWidth(String text){
        int width=0;
        for(char c:text.toCharArray())width+=c==' '?4:6;
        return width;
    }
    static String text(String value){
        StringBuilder b=new StringBuilder();
        for(char c:value.toCharArray()){
            if(c==' ')b.append(advance(4));
            else if(c>='A'&&c<='Z'||c>='0'&&c<='9'||c=='%'||c=='/')b.append((char)(0xE400+c));
            else throw new IllegalArgumentException("Unsupported HUD letter "+c);
        }
        return b.toString();
    }
    static String stage(TimingEngine.Stage stage){
        return switch(stage){case CHOPPING->"CHOP";case CUTTING->"CUT";case CRAFTING->"CRAFT";};
    }
    static String timing(TimingEngine.Stage stage,TimingEngine.Frame frame,int required,String feedback){
        String label=stage(stage)+" "+((frame.remainingTicks()+19)/20)+"S";
        String combo=required>=1&&required<=3?HudLayout.combo(frame.hits(),required):text(frame.hits()+"/"+required);
        int comboWidth=required>=1&&required<=3?8*required:textWidth(frame.hits()+"/"+required);
        String result=switch(feedback){case "GOOD"->"GOOD";case "PERFECT"->"PERF";case "MISS"->"MISS";default->"";};
        String row=text(label)+advance(4)+combo;
        int width=textWidth(label)+4+comboWidth;
        if(!result.isEmpty()&&width+4+textWidth(result)<=WIDTH){row+=advance(4)+text(result);width+=4+textWidth(result);}
        return center(HudLayout.timing(frame),row,width);
    }
    static String processing(TimingEngine.Stage stage,int percent){
        String label=stage(stage)+" "+Math.max(0,Math.min(100,percent))+"%";
        return center(HudLayout.processing(percent),text(label),textWidth(label));
    }
    static String center(String bar,String row,int width){
        if(width<0||width>WIDTH)throw new IllegalArgumentException("HUD row exceeds bar");
        int left=(WIDTH-width)/2;
        return bar+advance(-WIDTH)+advance(left)+row+advance(WIDTH-width-left);
    }
}
