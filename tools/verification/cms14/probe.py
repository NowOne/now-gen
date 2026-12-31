"""혼합 부하와 별개로 캐시 예열 뒤 경로당 20회 순차 조회한다."""
import json
import os
import time

import lab
import load
import measure
import psycopg

os.environ.update(lab.env())
out={}
with psycopg.connect(autocommit=True) as db:
    for key in load.PATHS:
        client=load.HTTPConnection("127.0.0.1",18114,timeout=30)

        def batch():
            start=time.perf_counter()
            rows=[load.read(client,key,"isolated-"+str(i)) for i in range(20)]
            if any(row["error"] for row in rows):
                raise RuntimeError(str(rows[0]))
            return dict(operations=20,seconds=time.perf_counter()-start)

        out[key]=measure.capture(db,batch)
        client.close()
(lab.HOME/"isolated.json").write_text(json.dumps(out,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
