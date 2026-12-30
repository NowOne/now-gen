export type RecoveryMode = 'NONE' | 'MEMORY' | 'DRAFT' | 'AUTO' | 'CUSTOM'
export type RecoveryTarget = {page:string;model:string;oid:string;version:string;schema:string}
export type RecoveryScope = {user:string;company:string;client:string}
type Values=Record<string,string>
type Snapshot={scope:RecoveryScope;target:RecoveryTarget;values:Values;expires:number;authorized:boolean}
export const secretName=/password|passwd|secret|token|credential|api[_-]?key|encvalue|salt|privatekey/i
export const captureInput='now:capture-input'
export function recoveryValues(
  policy:{resume:RecoveryMode;fields:string[];restoreFields?:string[]},
  current:Values, saved:boolean,
):Values {
  if (policy.resume==='NONE'||policy.resume==='DRAFT'||(policy.resume==='AUTO' && saved)) return {}
  const values:Values={}
  for (const name of policy.fields) {
    if (secretName.test(name) || !/^[a-zA-Z][a-zA-Z0-9_]{0,99}$/.test(name) ||
      !Object.hasOwn(current,name) || typeof current[name]!=='string') continue
    if (policy.resume==='CUSTOM' && !policy.restoreFields?.includes(name)) continue
    values[name]=current[name]
  }
  return values
}

export function currentScope(doc:Document): RecoveryScope {
  const data=doc.documentElement.dataset
  return {user:data.languageOwner??'',company:doc.getElementById('server-val-id')?.dataset.company??'',client:data.clientOid??''}
}
export function sameScope(a:RecoveryScope,b:RecoveryScope) {
  return Boolean(a.user && a.company && a.client && a.user===b.user && a.company===b.company && a.client===b.client)
}

// 한 탭당 한 건만 최대 5분간 보관한다. URL과 영구 저장소, 다른 창에 입력을 전달하지 않는다.
export class EditMemory {
  private entry?:Snapshot
  clear() {this.entry=undefined}
  hold(scope:RecoveryScope,target:RecoveryTarget,values:Values,now=Date.now()) {
    this.clear()
    if (!sameScope(scope,scope) || (target.oid && !target.version) || !Object.keys(values).length ||
        new TextEncoder().encode(JSON.stringify(values)).length>65536) return
    this.entry={scope:{...scope},target:{...target},values:{...values},expires:now+300000,authorized:false}
  }
  pending(now=Date.now()) {
    if (this.entry && now>=this.entry.expires) this.clear()
    return this.entry?.target.page
  }
  authorize(scope:RecoveryScope,now=Date.now()) {
    if (!this.pending(now) || !this.entry || !sameScope(this.entry.scope,scope)) {
      this.clear()
      return false
    }
    this.entry.authorized=true
    return true
  }
  status(target:RecoveryTarget,now=Date.now()) {
    if (!this.pending(now) || !this.entry?.authorized) return 'none'
    const prior=this.entry.target
    if (prior.page!==target.page || prior.model!==target.model || prior.oid!==target.oid) return 'none'
    return prior.version===target.version && prior.schema===target.schema ? 'ready':'conflict'
  }
  take(target:RecoveryTarget,now=Date.now()) {
    if (this.status(target,now)!=='ready') return
    const values=this.entry?.values
    this.clear()
    return values
  }
}
export const memory = new EditMemory()
