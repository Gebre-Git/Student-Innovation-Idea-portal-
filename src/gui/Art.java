package gui;

import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.paint.Color;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.shape.StrokeLineJoin;

class Art {
    static Canvas icon(String name,String color,int size) {
        String path=switch(name) {
            case "Minimize" -> "M5 12H19";
            case "Maximize" -> "M8 4H16Q20 4 20 8V16Q20 20 16 20H8Q4 20 4 16V8Q4 4 8 4Z";
            case "Restore" -> "M8 8V6Q8 3 11 3H18Q21 3 21 6V13Q21 16 18 16H16 M6 8H13Q16 8 16 11V18Q16 21 13 21H6Q3 21 3 18V11Q3 8 6 8Z";
            case "Close" -> "M5 5L19 19 M19 5L5 19";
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
    private void campusSign(double x,double y,double scale,double slope,String color) {
        g.save();
        g.translate(x,y);
        g.transform(scale,slope*scale,0,scale,0,0);
        g.setLineCap(StrokeLineCap.ROUND);
        line(color,"M0 9H14 M7 9V1 M2 3L7 9L12 3",2);
        shape(color,"M4 11H10L7 15Z");
        g.setFill(Color.web(color));
        g.setFont(javafx.scene.text.Font.font("SansSerif",javafx.scene.text.FontWeight.BOLD,13));
        g.fillText("SIT",19,12);
        g.restore();
    }

    private void school() {
        // Recessed glass lobby and the columns supporting the upper storey.
        shape("#164b45","M148 161L376 152L473 169V197H148Z");
        shape("#387b6a","M154 174L376 166L470 180V197H154Z");
        line(dark,"M153 182L376 177L470 186",2);
        for(int x=153;x<=375;x+=22) {
            box("#154d43",x+11,163,1.5,34);
            box(light,x,161,5,36);
            box(cream,x,161,1.5,36);
        }
        for(int x=390;x<=470;x+=16) box("#87bfaa",x,164,3,33);
        box(cream,148,197,325,3);

        // The front rises to the corner where the roof curves down over the side.
        shape("#81bda0","M139 99L376 66V160L139 168Z");
        shape("#559882","M376 66Q377 107 479 124V174L376 160Z");
        shape("#104c43","M171 100L327 78V162L171 167Z");
        for(int x=172;x<326;x+=5) {
            double top=100-(x-171)*.14;
            box("#23695c",x,top,3,167-(x-171)*.034-top);
        }
        g.save();
        g.beginPath();
        g.appendSVGPath("M376 70Q377 111 461 125V172L376 160Z");
        g.clip();
        box("#0d433e",376,70,86,105);
        shape("#397963","M382 164Q401 125 411 147T462 169V175H382Z");
        for(int x=377;x<461;x+=3) box("#216254",x,72,1.6,100);
        g.restore();
        shape("#a4d7b8","M139 99L376 66Q377 107 479 124V127Q377 111 376 72L139 104Z");
        shape("#e3f5da","M139 168L376 159Q387 164 479 173V176Q387 168 376 163L139 171Z");
        campusSign(332,84,.93,-.12,cream);
        campusSign(395,89,.54,.55,dark);
    }

    Canvas campus() {
        ellipse("#f6cf79",355,23,111,111);
        shape("#ffffffb8","M141 78Q147 66 160 69Q174 44 193 66Q212 63 217 78Z M423 59Q435 45 449 49Q466 24 488 49Q500 48 506 59Z");
        shape("#bfe4d6","M0 200Q67 128 162 133T356 110Q474 70 560 94V200Z");
        for(int x=100;x<590;x+=23) ellipse("#99cdbd",x,116+14*Math.cos(x),54,74);
        for(int x:new int[]{155,511}) tree(x,174,1.28,teal);
        tree(119,184,1.04,"#79b59a");
        school();
        tree(485,207,.85,"#85bda0");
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
