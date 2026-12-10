"""Compile-only API signatures for use when OpenJFX is not installed. Never packaged."""
from pathlib import Path
import subprocess, sys
stubs={
'javafx.application.Platform':'public class Platform { public static void runLater(Runnable r) {} }',
'javafx.event.Event':'public class Event {}',
'javafx.event.ActionEvent':'public class ActionEvent extends Event {}',
'javafx.event.EventHandler':'public interface EventHandler<T extends Event> { void handle(T e); }',
'javafx.beans.value.ObservableValue':'public interface ObservableValue<T> { void addListener(ChangeListener<? super T> l); }',
'javafx.beans.value.ChangeListener':'public interface ChangeListener<T> { void changed(ObservableValue<? extends T> o,T a,T b); }',
'javafx.beans.property.DoubleProperty':'public abstract class DoubleProperty implements javafx.beans.value.ObservableValue<Number> {}',
'javafx.collections.ObservableList':'public interface ObservableList<E> extends java.util.List<E> {}',
'javafx.geometry.Insets':'public class Insets { public Insets(double all){} }',
'javafx.stage.Window':'public class Window {}',
'javafx.scene.Scene':'public class Scene { public javafx.stage.Window getWindow(){return null;} }',
'javafx.scene.Node':'public abstract class Node { public final Scene getScene(){return null;} public final void setDisable(boolean b){} }',
'javafx.scene.Parent':'public abstract class Parent extends Node {}',
'javafx.scene.layout.Region':'public class Region extends javafx.scene.Parent { public final void setPadding(javafx.geometry.Insets i){} }',
'javafx.scene.layout.Pane':'public class Pane extends Region { public javafx.collections.ObservableList<javafx.scene.Node> getChildren(){return null;} }',
'javafx.scene.layout.VBox':'public class VBox extends Pane { public VBox(double spacing){} }',
'javafx.scene.layout.HBox':'public class HBox extends Pane { public HBox(double spacing){} }',
'javafx.scene.control.Control':'public abstract class Control extends javafx.scene.layout.Region {}',
'javafx.scene.control.ScrollPane':'public class ScrollPane extends Control { public ScrollPane(javafx.scene.Node n){} public final void setFitToWidth(boolean b){} }',
'javafx.scene.control.Labeled':'public abstract class Labeled extends Control { public final void setText(String s){} public final void setWrapText(boolean b){} }',
'javafx.scene.control.Label':'public class Label extends Labeled { public Label(String s){} }',
'javafx.scene.control.ButtonBase':'public abstract class ButtonBase extends Labeled { public final void setOnAction(javafx.event.EventHandler<javafx.event.ActionEvent> h){} }',
'javafx.scene.control.Button':'public class Button extends ButtonBase { public Button(String s){} }',
'javafx.scene.control.TextInputControl':'public abstract class TextInputControl extends Control { public final String getText(){return null;} public final void setText(String s){} }',
'javafx.scene.control.TextField':'public class TextField extends TextInputControl { public TextField(String s){} }',
'javafx.scene.control.ComboBoxBase':'public abstract class ComboBoxBase<T> extends Control { public final void setValue(T value){} public final T getValue(){return null;} }',
'javafx.scene.control.ComboBox':'public class ComboBox<T> extends ComboBoxBase<T> { public ComboBox(){} public final javafx.collections.ObservableList<T> getItems(){return null;} }',
'javafx.scene.control.Slider':'public class Slider extends Control { public Slider(double a,double b,double c){} public final void setShowTickLabels(boolean b){} public final void setShowTickMarks(boolean b){} public final void setMajorTickUnit(double n){} public final javafx.beans.property.DoubleProperty valueProperty(){return null;} public final void setValue(double n){} public final double getValue(){return 0;} }',
'javafx.stage.FileChooser':'public final class FileChooser { public FileChooser(){} public final void setTitle(String s){} public final void setInitialDirectory(java.io.File f){} public final void setInitialFileName(String s){} public javafx.collections.ObservableList<ExtensionFilter> getExtensionFilters(){return null;} public java.io.File showOpenDialog(Window w){return null;} public java.io.File showSaveDialog(Window w){return null;} public static final class ExtensionFilter { public ExtensionFilter(String s,String... ext){} } }',
}
def compile_stubs(root):
    root=Path(root); sources=root/'src'; classes=root/'classes'; classes.mkdir(parents=True)
    for name,body in stubs.items():
        pkg,cl=name.rsplit('.',1); f=sources/Path(*pkg.split('.'))/(cl+'.java');f.parent.mkdir(parents=True,exist_ok=True);f.write_text('package '+pkg+';\n'+body+'\n')
    subprocess.run(['javac','--release','17','-d',str(classes),*map(str,sources.rglob('*.java'))],check=True)
    return str(classes)
