package gui;

import model.Role;
import static model.Role.*;
import java.time.LocalDateTime;
import java.util.*;

class Workspace {
    enum Status {
        SUBMITTED("Submitted"), UNDER_REVIEW("Under review"), APPROVED("Approved"), REJECTED("Rejected");
        final String label;
        Status(String label) { this.label = label; }
        public String toString() { return label; }
    }
    static class Person {
        String name;
        final String email, password;
        Role role;
        Person(String name, String email, String password, Role role) {
            this.name=name;
            this.email=email;
            this.password=password;
            this.role=role;
        }
        public String toString() { return name; }
    }
    record Event(String text, Person actor, LocalDateTime time) {}
    static class Idea {
        String title, description, category;
        Person author, helper;
        Status status = Status.SUBMITTED;
        Set<Person> team = new LinkedHashSet<>();
        List<Event> history = new ArrayList<>(), feedback = new ArrayList<>();
        Idea(Person author, String title, String description, String category, LocalDateTime time) {
            this.author=author;
            this.title=title;
            this.description=description;
            this.category=category;
            team.add(author);
            history.add(new Event("Submitted",author,time));
        }
        boolean canRead(Person p) { return p.role!=HELPER || helper==p; }
        boolean canReadFeedback(Person p) { return p.role==ADMIN || team.contains(p) || helper==p; }
        boolean open() { return status==Status.SUBMITTED || status==Status.UNDER_REVIEW; }
        void assign(Person admin, Person person) {
            if(admin.role!=ADMIN || person.role!=HELPER) throw new IllegalArgumentException();
            helper=person;
        }
        void comment(Person admin, String text, LocalDateTime time) {
            if(admin.role!=ADMIN || text.isBlank()) throw new IllegalArgumentException();
            feedback.add(0,new Event(text.strip(),admin,time));
        }
        void change(Person admin, Status next, String note, LocalDateTime time) {
            if(admin.role!=ADMIN || !open() ||
                (status==Status.SUBMITTED ? next!=Status.UNDER_REVIEW : next!=Status.APPROVED && next!=Status.REJECTED)
                || next==Status.REJECTED && note.isBlank()) throw new IllegalArgumentException();
            if(!note.isBlank()) comment(admin,note,time);
            history.add(new Event(status+" → "+next,admin,time));
            status=next;
        }
    }
    record Activity(Idea idea, String description, LocalDateTime time, String icon, Person audience) {}
    final List<String> categories = new ArrayList<>(List.of("Technology & Software","Education","Healthcare","Agriculture","Environment","Business & Entrepreneurship","Engineering","Social Innovation"));
    final List<Person> people = new ArrayList<>();
    final List<Idea> ideas = new ArrayList<>();
    final List<Activity> feed = new ArrayList<>();
    Person person(String name,Role role) {
        var p=new Person(name,name.split(" ")[0].toLowerCase(Locale.ROOT)+"@sit.edu","portal",role);
        people.add(p);
        return p;
    }
    final Person student=person("Hana Tesfaye",STUDENT), admin=person("Selam Bekele",ADMIN), helper=person("Dawit Alemu",HELPER);
    final Person abel=person("Abel Haile",STUDENT), sara=person("Sara Desta",STUDENT), noah=person("Noah Tadesse",STUDENT), liya=person("Liya Yonas",STUDENT);
    void log(Idea idea,String text,String icon,Person audience, LocalDateTime time) {
        feed.add(0,new Activity(idea,text,time,icon,audience));
    }
    void join(Person p,Idea i) {
        if(p.role!=STUDENT || !i.team.add(p)) throw new IllegalArgumentException();
        log(i,"You joined the team for ","team",p,LocalDateTime.now());
    }
    Idea submit(Person p,String title,String description,String category) {
        if(p.role!=STUDENT) throw new IllegalArgumentException();
        if(!categories.contains(category)) categories.add(category);
        Idea i=new Idea(p,title,description,category,LocalDateTime.now());
        ideas.add(0,i);
        log(i,"You submitted ","bulb",p,LocalDateTime.now());
        return i;
    }
    Workspace() {
        person("Tigist Girma",HELPER);
        var now=LocalDateTime.now();
        var water=new Idea(student,"Smart Irrigation System","Use low-cost soil moisture sensors to water the campus garden only when needed. A solar-powered controller opens each valve based on the moisture level in its planting bed.\n\nWe’ll pilot the system in two garden plots and compare water use and plant growth over six weeks.","Agriculture",now.minusDays(3));
        water.team.addAll(List.of(abel,sara));
        water.assign(admin,helper);
        water.change(admin,Status.UNDER_REVIEW,"Please include a cost estimate for the sensors and describe how the team will measure water savings.",now.minusHours(2));
        var books=new Idea(student,"Campus Book Exchange","Create a shared catalogue where students can list used textbooks and arrange exchanges at the library.","Education",now.minusDays(5));
        var recycle=new Idea(student,"EcoSort Waste Tracker","Track how much material is recycled in each residence hall using digital scales and weekly collection reports.","Environment",now.minusDays(12));
        recycle.change(admin,Status.UNDER_REVIEW,"",now.minusDays(6));
        recycle.change(admin,Status.APPROVED,"The facilities team can support a pilot in two halls.",now.minusDays(2));
        var shuttle=new Idea(abel,"Campus Shuttle Tracker","Display live shuttle positions and estimated arrival times at the busiest campus stops.","Technology & Software",now.minusDays(4));
        shuttle.team.addAll(List.of(student,noah,liya));
        shuttle.assign(admin,helper);
        var solar=new Idea(sara,"Solar Charging Stations","Build shaded outdoor study benches with solar charging ports near the library.","Engineering",now.minusDays(7));
        solar.team.addAll(List.of(student,abel));
        solar.change(admin,Status.UNDER_REVIEW,"Please attach a site plan.",now.minusDays(4));
        var peer=new Idea(liya,"Peer Tutoring Network","Match first-year students with volunteer tutors for weekly small-group study sessions.","Education",now.minusDays(2));
        peer.team.add(noah);
        var clinic=new Idea(noah,"Campus Clinic Queue","Let students reserve a place in line before arriving at the campus clinic.","Healthcare",now.minusDays(9));
        clinic.change(admin,Status.UNDER_REVIEW,"",now.minusDays(7));
        clinic.change(admin,Status.REJECTED,"The clinic already offers this service through its appointment system.",now.minusDays(3));
        ideas.addAll(List.of(peer,water,shuttle,books,solar,clinic,recycle));
        log(recycle,"Your idea was approved • ","check",student,now.minusDays(2));
        log(shuttle,"You joined the team for ","team",student,now.minusDays(1));
        log(water,"Admin left feedback on ","chat",null,now.minusHours(2));
    }
}
