package gui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

class Art {
    static Canvas icon(String name,String color,int size) {
        String path=switch(name) {
            case "home" -> "M3 3H10V10H3Z M14 3H21V10H14Z M3 14H10V21H3Z M14 14H21V21H14Z";
            case "browse" -> "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M16 8L13.5 13.5L8 16L10.5 10.5Z";
            case "search" -> "M18 10.5A7.5 7.5 0 1 1 3 10.5A7.5 7.5 0 1 1 18 10.5 M16 16L21 21";
            case "bulb" -> "M9 17C9 14 5 14 5 9A7 7 0 1 1 19 9C19 14 15 14 15 17Z M9 20H15 M11 23H13";
            case "team" -> "M13 8A4 4 0 1 1 5 8A4 4 0 1 1 13 8 M2 21V19Q2 14 9 14T16 19V21 M16 4Q22 8 16 12 M18 15Q22 16 22 20";
            case "exit" -> "M10 3H4V21H10 M9 12H22 M17 7L22 12L17 17";
            case "plus" -> "M4 12H20 M12 4V20";
            case "right" -> "M9 6L15 12L9 18";
            case "arrow" -> "M4 12H20 M14 6L20 12L14 18";
            case "back" -> "M20 12H4 M10 6L4 12L10 18";
            case "chat" -> "M4 21L5 16Q2 14 2 10C2 -1 22 -1 22 10Q22 20 9 18Z M8 10H16";
            case "check" -> "M22 12A10 10 0 1 1 2 12A10 10 0 1 1 22 12 M7 12L11 16L17 9";
            case "leaf" -> "M4 18Q-1 7 11 6Q18 5 21 2Q23 23 6 19 M2 22L15 10";
            case "book" -> "M12 6Q7 3 2 5V19Q7 17 12 20Q17 17 22 19V5Q17 3 12 6V20";
            case "sun" -> "M17 12A5 5 0 1 1 7 12A5 5 0 1 1 17 12 M12 2V4 M12 20V22 M2 12H4 M20 12H22 M5 5L6 6 M18 18L19 19 M5 19L6 18 M18 6L19 5";
            case "bus" -> "M4 17V6Q4 3 7 3H17Q20 3 20 6V17Q20 19 18 19H6Q4 19 4 17Z M4 7H20 M4 13H20 M7 16H8 M16 16H17 M6 19V21 M18 19V21";
            case "recycle" -> "M8 8L11 3Q12 1 14 4L17 9 M17 5V9H13 M19 12L22 17Q23 20 20 20H14L17 17 M14 20L17 23 M10 20H4Q1 20 3 16L6 11 M2 12L6 11L7 15";
            case "calendar" -> "M3 5H21V21H3Z M3 10H21 M8 3V7 M16 3V7";
            case "categories" -> "M3 3H12L22 13L13 22L3 12Z M8 8H8.5";
            case "queue" -> "M4 5H6 M10 5H21 M4 12H6 M10 12H21 M4 19H6 M10 19H21";
            default -> "M12 2V22 M2 12H22";
        };
        Canvas c=new Canvas(size,size);
        var g=c.getGraphicsContext2D();
        g.scale(size/24.,size/24.);
        g.setLineCap(StrokeLineCap.ROUND);
        g.setLineJoin(StrokeLineJoin.ROUND);
        g.setStroke(Color.web(color));
        g.setLineWidth(1.8);
        g.beginPath();
        g.appendSVGPath(path);
        g.stroke();
        return c;
    }

    private final Canvas canvas=new Canvas(560,200);
    private final GraphicsContext g=canvas.getGraphicsContext2D();
    private final String dark="#23645f", teal="#529c8f", light="#aed9c8", cream="#f8fff3";
    void box(String color,double x,double y,double w,double h) {
        g.setFill(Color.web(color));
        g.fillRect(x,y,w,h);
    }
    void shape(String color,String path) {
        g.beginPath();
        g.appendSVGPath(path);
        g.setFill(Color.web(color));
        g.fill();
    }
    void ellipse(String color,double x,double y,double w,double h) {
        g.setFill(Color.web(color));
        g.fillOval(x,y,w,h);
    }
    void line(String color,String path,double width) {
        g.beginPath();
        g.appendSVGPath(path);
        g.setStroke(Color.web(color));
        g.setLineWidth(width);
        g.stroke();
    }
    void tree(double x,double y,double s,String color) {
        g.save();
        g.translate(x,y);
        g.scale(s,s);
        ellipse(color,-18,-78,36,57);
        ellipse(color,-23,-61,45,44);
        line(dark,"M0 0V-61 M0 -30L-14 -47 M0 -41L11 -54",1.5);
        g.restore();
    }
    void wing(int x,int y,int count) {
        int w=count*19+9;
        box("#e2f2df",x,y,w,100);
        box(light,x,y+4,w,7);
        box(teal,x-3,y-3,w+6,5);
        for(int i=0;i<count;i++) for(int j=0;j<3;j++){
            int a=x+9+i*19,b=y+14+j*23;
            box(teal,a,b,10,16);
            box(dark,a,b,10,3);
            box(light,a+4,b,1,16);
        }
    }
    Canvas campus() {
        ellipse("#f6cf79",355,23,111,111);
        shape("#ffffffb8","M141 78Q147 66 160 69Q174 44 193 66Q212 63 217 78Z M423 59Q435 45 449 49Q466 24 488 49Q500 48 506 59Z");
        shape("#bfe4d6","M0 200Q67 128 162 133T356 110Q474 70 560 94V200Z");
        for(int x=100;x<590;x+=23) ellipse("#99cdbd",x,116+14*Math.cos(x),54,74);
        for(int x:new int[]{155,186,462,511}) tree(x,174,1.28,teal);
        wing(176,115,6);
        wing(347,105,7);
        box(cream,290,66,54,76);
        box(light,329,66,15,76);
        box(dark,286,62,62,5);
        shape(teal,"M286 62L317 27L348 62Z");
        shape(dark,"M317 27L348 62H330Z");
        box(dark,316,12,1.6,19);
        shape("#e4a64d","M317 12L337 17L317 22Z");
        ellipse(dark,296,72,26,26);
        ellipse(cream,298,74,22,22);
        line(dark,"M309 77V85L316 88",1.6);
        box("#f5f9e8",244,128,145,70);
        box(teal,249,132,135,56);
        shape(dark,"M232 129L316 94L400 129Z");
        shape(cream,"M240 129L316 99L392 129Z");
        shape(light,"M258 125L316 104L374 125Z");
        ellipse(teal,310,110,12,12);
        for(int x=254;x<390;x+=23){
            box(cream,x,134,11,55);
            box(light,x+8,134,3,55);
            box(cream,x-2,134,15,5);
            box(cream,x-2,183,15,6);
        }
        box(cream,238,129,157,5);
        box(dark,239,189,155,3);
        box(teal,233,194,167,3);
        tree(194,195,1.04,"#79b59a");
        tree(136,202,.78,"#62aa91");
        tree(454,200,.93,"#85bda0");
        tree(509,202,1.65,"#3f907d");
        tree(551,205,1.21,"#72b29a");
        for(int x=68;x<240;x+=16) ellipse(x%3==0?dark:teal,x,181+9*Math.sin(x),42,39);
        for(int x=393;x<580;x+=14) ellipse(x%3==0?teal:dark,x,177+10*Math.sin(x),47,46);
        line(dark,"M221 41Q227 39 231 45Q234 38 241 37 M246 61Q251 60 254 64Q257 59 262 59 M410 74Q415 72 419 77Q423 71 429 71",1.7);
        g.setLineDashes(4,5);
        line(teal,"M4 121C87 113 30 61 27 90S90 104 111 61",1.5);
        g.setLineDashes();
        shape(teal,"M84 48L147 28L122 70L111 54L102 66L103 54Z");
        shape(dark,"M103 54L147 28L111 54L102 66Z");
        return canvas;
    }
}
