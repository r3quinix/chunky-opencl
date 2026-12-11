import dev.thatredox.chunkynative.util.Reflection;
public class TestReflection {
    static class Parent { private final String entities="parent"; private final String optional=null; }
    static class Child extends Parent {}
    static class Grandchild extends Child {}
    static class Shadow extends Parent { private final String entities="shadow"; }
    public static class PublicValues { public int value=7; }
    static void check(boolean ok,String message){if(!ok)throw new AssertionError(message);}
    public static void main(String[] args){
        if(args.length==1){ // reproduce original failure before testing patched build
            boolean failed=false;try{Reflection.getFieldValue(new Child(),"entities",String.class);}catch(RuntimeException e){failed=e.getCause() instanceof NoSuchFieldException;}
            check(failed,"old subclass crash not reproduced");System.out.println("PASS reproduced original NoSuchFieldException");return;
        }
        check(Reflection.getFieldValue(new Parent(),"entities",String.class).equals("parent"),"direct field");
        check(Reflection.getFieldValue(new Child(),"entities",String.class).equals("parent"),"inherited private field");
        check(Reflection.getFieldValue(new Grandchild(),"entities",String.class).equals("parent"),"two levels");
        check(Reflection.getFieldValue(new Shadow(),"entities",String.class).equals("shadow"),"nearest declaration");
        check(Reflection.getFieldValueNullable(new Child(),"optional",String.class)==null,"nullable inherited");
        check(Reflection.getFieldValueNullable(new Child(),"entities",String.class).equals("parent"),"nullable lookup");
        boolean missing=false;try{Reflection.getFieldValue(new Child(),"absent",String.class);}catch(RuntimeException e){missing=e.getCause() instanceof NoSuchFieldException;}check(missing,"missing fails closed");
        boolean wrong=false;try{Reflection.getFieldValue(new Child(),"entities",Integer.class);}catch(RuntimeException e){wrong=true;}check(wrong,"wrong type fails closed");
        boolean nullRejected=false;try{Reflection.getFieldValue(new Child(),"optional",String.class);}catch(RuntimeException e){nullRejected=true;}check(nullRejected,"non-null contract");
        var a=new PublicValues();var b=new PublicValues();b.value=1;Reflection.copyPublic(a,b);check(b.value==7&&Reflection.equalsPublic(a,b),"public methods preserved");
        System.out.println("PASS 10 reflection regression checks");
    }
}
