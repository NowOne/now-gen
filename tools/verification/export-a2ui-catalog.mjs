import {spawnSync} from 'node:child_process'
const args=process.argv.slice(2)
if(args.length!==1||!['--check','--write'].includes(args[0]))throw Error('사용법: --check 또는 --write')
const status=spawnSync(process.execPath,['tools/verify.mjs',...args],{cwd:new URL('../../ui/runtime/',import.meta.url),stdio:'inherit'})
if(status.error)throw status.error
process.exitCode=status.status??1
