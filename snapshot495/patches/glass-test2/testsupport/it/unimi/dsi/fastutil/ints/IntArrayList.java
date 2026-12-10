package it.unimi.dsi.fastutil.ints;
// Test-only stand-in for the missing runtime library. Never packaged in plugin.
public final class IntArrayList {
 private final java.util.ArrayList<Integer> data;
 public IntArrayList(int capacity){data=new java.util.ArrayList<>(capacity);}
 public boolean add(int value){return data.add(value);}
 public int getInt(int i){return data.get(i);}
 public int size(){return data.size();}
}
