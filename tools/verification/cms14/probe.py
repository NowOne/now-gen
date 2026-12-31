"""혼합 부하와 별개로 캐시 예열 뒤 경로당 20회 순차 조회한다."""
import argparse
import json
import os
import time

import lab
import load
import measure
import psycopg

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument("--single20", action="store_true", help="기존 목록 두 면 조회에 단일 요청 20건 추가")
args = parser.parse_args()

os.environ.update(lab.env())
out={}
with psycopg.connect(autocommit=True) as db:
    for key in load.paths(args.single20):
        client=load.HTTPConnection("127.0.0.1",18114,timeout=30)

        def batch():
            start=time.perf_counter()
            rows=[load.read(client,key,"isolated-"+str(i)) for i in range(20)]
            for row in rows:
                if row["error"]:
                    raise RuntimeError(str(row))
            return dict(operations=20,seconds=time.perf_counter()-start)

        out[key]=measure.capture(db,batch)
        client.close()
(lab.HOME/"isolated.json").write_text(json.dumps(out,ensure_ascii=False,indent=2)+"\n",encoding="utf8")
