"""모든 수치는 로컬 시험 클러스터와 후보 JVM에 한정한다."""
import json
import os
import platform
import sys
import threading
from types import SimpleNamespace

import psutil
import psycopg
import lab
import load


def capture(db, operation):
    db.execute("select pg_stat_statements_reset()")
    java = psutil.Process(int((lab.HOME/"java.pid").read_text()))
    pg = psutil.Process(int((lab.DATA/"postmaster.pid").read_text().splitlines()[0]))
    done = threading.Event()
    samples = []
    def sample():
        processes = [java, pg, *pg.children()]
        for p in processes:
            p.cpu_percent()
        while not done.wait(.25):
            waits = db.execute("""select coalesce(wait_event_type,'executing'),count(*) from pg_stat_activity
              where backend_type='client backend' and state='active' and pid<>pg_backend_pid() group by 1""").fetchall()
            samples.append((java.cpu_percent(), sum(p.cpu_percent() for p in processes[1:] if p.is_running()),
                            java.memory_info().rss,dict(waits)))
    thread=threading.Thread(target=sample)
    thread.start()
    try:
        result=operation()
    finally:
        done.set()
        thread.join()
    statements=db.execute("""select calls, round(total_exec_time::numeric,2)::float, shared_blks_hit, shared_blks_read,
        round(shared_blk_read_time::numeric,3)::float, left(query,180)
        from pg_stat_statements where query like 'select %' and query not like '%pg_stat%'
        order by total_exec_time desc""").fetchall()
    result["db"]=dict(selectCalls=sum(r[0] for r in statements), hits=sum(r[2] for r in statements),
        reads=sum(r[3] for r in statements),ioReadMs=sum(r[4] for r in statements), top=statements[:5])
    if samples:
        result["sampling"]=dict(samples=len(samples), javaCpuPct=round(sum(s[0] for s in samples)/len(samples),1),
            dbCpuPct=round(sum(s[1] for s in samples)/len(samples),1),javaPeakMiB=max(s[2] for s in samples)//1048576,
            activity=dict(sum((load.Counter(s[3]) for s in samples),load.Counter())))
    return result


def run(label):
    os.environ.update(lab.env())
    options=SimpleNamespace(port=18114,timeout=30,warmup=2,samples=100,psql=str(lab.BIN/"psql.exe"))
    with psycopg.connect(autocommit=True) as db:
        report=dict(system=platform.platform(),cpu=platform.processor(),logical=psutil.cpu_count(),
                    ramMiB=psutil.virtual_memory().total//1048576,db=db.execute("select version()").fetchone()[0],
                    paths=load.PATHS, stages=[], probes={})
        for name in load.PATHS:
            def probe():
                client=load.HTTPConnection("127.0.0.1",18114,timeout=30)
                try:
                    return load.read(client,name,"probe-"+name)
                finally:
                    client.close()
            report["probes"][name]=capture(db,probe)
            print(name,report["probes"][name]["ms"],report["probes"][name]["error"],flush=True)
        for index,count in enumerate([1,100,150]):
            result=capture(db,lambda:load.stage(options,count,index))
            report["stages"].append(result)
            (lab.HOME/(label+".json")).write_text(json.dumps(report,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
            print(count,result["seconds"],[(k,v["p95ms"],v["ok"]) for k,v in result["routes"].items()],flush=True)
            if any(r["errors"] for r in result["routes"].values()) or not result["write"]["changed"]:
                raise RuntimeError("조회 결과 또는 발행 후 검증 실패")


if __name__=="__main__":
    run(sys.argv[1])
