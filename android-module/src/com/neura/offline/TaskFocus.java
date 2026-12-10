package com.neura.offline;
final class TaskFocus {
    private TaskFocus(){}
    static int next(boolean[] waiting,int from){for(int i=Math.max(0,from+1);i<waiting.length;i++)if(waiting[i])return i;return -1;}
    static int after(boolean[] waiting,int from){int next=next(waiting,from);return next>=0?next:next(waiting,-1);}
    static int automatic(String[] times,boolean[] waiting,String now){
        int lastDue=-1;
        for(int i=0;i<times.length;i++)if(times[i].compareTo(now)<=0)lastDue=i;
        if(lastDue>=0&&waiting[lastDue])return lastDue;
        return after(waiting,lastDue);
    }
}
