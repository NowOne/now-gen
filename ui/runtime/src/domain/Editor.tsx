import { BoardAccess, boardInput, boardScope, useDepartments, accessSummary } from './BoardAccess'
import { checkSteps,useSteps,type Steps } from './steps'
import { useEditHistory, type HistoryPolicy } from './editHistory'
import { Writing } from './Writing'
import { Preview } from './Preview'
import { eligibility } from './eligibility'
import { currentScope } from './recovery'
import { Picker } from './Picker'
import { saveOperation, savePlan } from './composite'
import { compileRules, hasRules } from './conditions'
import { formFields, issue, normalized, type Changes } from './input'
import { DraftBar, draftPolicy } from './DraftBar'
import { message } from '../network/messages'
import { pagePolicy } from './grid'
import { mayLeave, useEditGuard } from './lifecycle'
import { acceptsSetting, configControl, configError } from './settings'
import { useState } from 'react'
import { useAttachment } from './Attachment'
import { useMutation, useQuery } from '@tanstack/react-query'
import { useForm } from 'react-hook-form'
import { fields, type Widget, type Row, type Screen, type Field } from '../contracts'
import { executeAction } from './Actions'
import { load, t } from '../network/api'
import { Button, ErrorText, Modal } from '../ui'
import { Info, Pencil, Plus, Trash2 } from 'lucide-react'
import {
  bind,
  buildInput,
  caption,
  dateInput,
  editable,
  fixed,
  format,
  label,
  mutation,
  reference,
  recordSource,
  value,
} from './policy'
type Props = {
  screen: Screen
  widget: Widget
  parent?: Row
  row: Row
  mode: 'get' | 'create' | 'update' | 'delete'
  close: () => void
  done: () => void
  page?: { index: number; previous?: () => void; next?: () => void }
}
export function Editor(props: Props) {
  const { widget: w, mode, row, close } = props
  const {post,lookup,oid}=recordSource(w,row)
  const fetchRow = Boolean(
    row.oid && lookup && ['get', 'update'].includes(mode) && w.entity !== 'AmPermHashList',
  )
  const q = useQuery({
    queryKey: ['record', lookup, oid],
    queryFn: ({ signal }) => load(lookup, { oid }, signal),
    enabled: fetchRow,
    gcTime: 0,
  })
  const title = {
    get: t('상세 정보', 'Details'),
    delete: t('삭제 확인', 'Delete record'),
    update: message('action.update'),
    create: message('action.create'),
  }[mode]
  const icon = {
    get: Info,
    delete: Trash2,
    update: Pencil,
    create: Plus,
  }[mode]
  return (
    <Modal title={title} icon={icon} close={() => mayLeave() && close()} structured>
      {fetchRow && q.isPending ? (
        <div className="dialog-body">{t('조회 중…', 'Loading…')}</div>
      ) : q.error ? (
        <div className="dialog-body"><ErrorText error={q.error} /></div>
      ) : fetchRow && !q.data?.list.length ? (
        <div className="dialog-body"><p>항목이 없습니다.</p></div>
      ) : props.screen.flow==='cms-content' && w.entity==='CmsContent' && (mode==='create'||mode==='update') ? (
        <Writing {...props} row={{...row,...q.data?.list[0]}}/>
      ) : (
        <CmCrud
          {...props}
          row={{ ...row, ...q.data?.list[0], ...(post ? { oid: row.oid, cntOid: row.cntOid } : {}) }}
        />
      )}
    </Modal>
  )
}
export function CmCrud({ screen: s, widget: w, row, mode, parent, close, done, page }: Props) {
  const [picker, setPicker] = useState<Field>()
  const [owner] = useState(()=>currentScope(document))
  let inputs = editable(s,w)
  let steps:Steps=[]
  let historyPolicy:HistoryPolicy|undefined
  let invalid = false
  let evaluate: ReturnType<typeof compileRules> | undefined
  try {
    const route = s.origin ?? s.route
    const views = document.documentElement.dataset.solutionViews
    inputs = formFields(route,w.entity,inputs,views)
    const layout = views && JSON.parse(views)?.[route]?.form
    const rules = layout?.model === w.entity ? layout.rules : undefined
    if(layout?.model===w.entity && (mode==='create'||mode==='update')) historyPolicy=layout.history
    if(layout?.model===w.entity && layout.steps && (mode==='create'||mode==='update')) steps=checkSteps(layout.steps,inputs)
    if ((mode === 'create' || mode === 'update') && (rules || hasRules(w.entity)))
      evaluate = compileRules(w.entity,inputs,rules)
  } catch { invalid=true }
  const [changes, change] = useState<Changes>({})
  const draft = draftPolicy(s.origin ?? s.route,w.entity,inputs)
  const board = (s.origin ?? s.route) === 'cms-board' && w.entity === 'CmsBoard' && mode !== 'delete'
  const defaults: Row = {
    ...Object.fromEntries(
      inputs.map((f) => [f.name, f.default ?? f.choices?.[0]?.value ?? (f.type === 'Switch' ? 'N' : '')]),
    ),
    ...(w.entity === 'ShareIpFilter' && w.kind === 'InputGrid' ? { ipTitle: parent?.userId } : {}),
    ...fixed(s, w),
    ...row,
    ...bind(w, parent, 'edit'),
    ...(board ? { boardScope: boardScope(row.boardType) } : {}),
  }
  for (const f of inputs)
    if (f.type === 'DataPicker') defaults[f.name] = dateInput(defaults[f.name])
  const {
    reset,
    getValues,
    register,
    control,
    setValue,
    watch,
    trigger,
    handleSubmit,
    formState: { errors, isDirty },
  } = useForm<Row>({ defaultValues: defaults })
  const conditions = evaluate?.(watch(),row)
  const flow=useSteps(steps,owner,[s.route,w.entity,mode,row.oid,row.updateTime,parent?.oid,document.documentElement.dataset.solutionViews],
    inputs,steps.length?watch():{},changes,setValue,change)
  async function advance(){
    if(flow.more && await trigger(flow.current.fields,{shouldFocus:true}))flow.go(flow.index+1)
  }
  const scope = board ? watch('boardScope') : undefined
  const staffBoard = board && scope !== 'PUBLIC'
  const lookup = useDepartments(scope)
  const departments = lookup.isSuccess && !lookup.isFetching ? lookup.data : []
  const access = board ? { boardScope: scope, deptOid: watch('deptOid'), writeYn: watch('writeYn'), commentYn: watch('commentYn') } : {}
  const settings = useQuery({
    queryKey: ['settings', s.route, parent?.oid],
    enabled: w.entity === 'ShareConfig' && mode !== 'delete',
    queryFn: ({ signal }) => load('listShareSettings', {}, signal),
    gcTime: 0,
  })
  const history = useQuery({
    queryKey: ['changes', row.oid],
    enabled: w.entity === 'ShareHistory' && mode === 'get' && !!row.oid,
    queryFn: ({ signal }) => load('getShareHistoryChanges', { oid: row.oid }, signal),
    gcTime: 0,
  })
  const delta = history.data?.list[0]
  const config = w.entity === 'ShareConfig' ? configControl(watch('configInfo')) : undefined
  const key = value(watch('configId'))
  const definition = settings.data?.list.find((item) => item.key === key)
  const attachment = useAttachment(w.entity === 'CmsContent' && (mode === 'create' || mode === 'update'))
  const plan = savePlan(s.origin??s.route,w.operations[mode],document.documentElement.dataset.solutionViews)
  const [committed, markCommitted] = useState<Row>()
  const edits=useEditHistory(committed?undefined:historyPolicy,owner,inputs,historyPolicy?watch():{},changes,setValue,change)
  const save = useMutation({
    mutationFn: async (values: Row) => {
      if(flow.current&&!flow.valid())throw Error(t('접속 정보가 변경되었습니다.','Session changed.'))
      values={...values}
      for(const name of flow.skipped)values[name]=defaults[name]
      const state = evaluate?.(values,row)
      const active = {...changes}
      for(const name of flow.skipped)delete active[name]
      if (state) for (const [key, rule] of Object.entries(state.states)) {
        if (!rule.enabled || rule.computed) delete active[key]
        if (rule.enabled && rule.computed) {
          const f = inputs.find(field => field.name === key)!
          if (issue(w.entity,{...f,required:rule.required},state.values[key]) || state.values[key] === '')
            throw Error(label(f) + t(' 계산값을 확인하세요.', ' Check the calculated value.'))
        }
      }
      const raw = mode === 'delete' ? row : buildInput(s, w, state?.values ?? values, row, parent, active)

      const input = board ? boardInput(raw, row, values, departments) : raw
      const action = mutation(w, mode, input, parent)
      if (w.entity==='AmPermHashList' && 'permList' in action.vars && action.vars.permList) {
        const ids=action.vars.permList
        const visible=new Set<string>()
        // 전체 목록 대신 선택한 권한만 같은 회사의 현재 목록과 대조한다.
        for(let offset=0;offset<ids.length;offset+=50){
          const part=ids.slice(offset,offset+50)
          const {list}=await load('listWithPageAmPerm',{searchParam:{
            needPage:true,page:0,size:50,isOr:true,columnList:part.map(keyword=>({column:'oid',keyword,opType:'EQUAL'})),
          }})
          for(const item of list) if((!item.compOid||item.compOid===owner.company) &&
              (!parent?.clientOid||item.clientOid===parent.clientOid) &&
              (!item.itemStatus||item.itemStatus==='ENABLED')) visible.add(value(item.oid))
        }
        if(JSON.stringify(currentScope(document))!==JSON.stringify(owner)) throw Error(t('접속 정보가 변경되었습니다.','Session changed.'))
        const review=eligibility(ids,new Set(),id=>visible.has(id)?undefined:t('권한 회수 또는 비활성','Revoked or disabled'),'confirm',ids)
        if(!review.ready.length){
          setValue('permOid',review.valid.join(','),{shouldDirty:true})
          throw Error(t('실행 가능 ','Eligible ')+review.valid.length+' · '+
            review.rejected.map(item=>item.id+' '+item.reason).join(', ')+t(' · 대상을 다시 확인하세요.',' · Review selection.'))
        }
        action.vars.permList=review.ready
      }
      // 상세 조회 직후의 경쟁은 서버의 저장 시점 버전 검사로 막는다.
      const {lookup,oid}=recordSource(w,row)
      if (mode==='update' && oid && lookup && (row.updateTime!=null || row.draftRevOid!=null)) {
        const latest=(await load(lookup,{oid})).list[0]
        const version=(item:Row)=>value(item.draftRevOid??item.updateTime)
        if (!latest || version(latest)!==version(row)) {
          const changed = inputs.filter(f=>f.type!=='Hidden'&&!/password|secret|token/i.test(f.name)
            && value(row[f.name])!==value(latest?.[f.name])).map(label)
          throw Error(t('원본이 변경되었습니다. 입력을 유지합니다.', 'Source changed. Your input is preserved.')
            + ' ' + changed.join(', ') + ' · ' + version(row) + ' → ' + (latest?version(latest):'—'))
        }
      }
      if (attachment.selected && !committed) input.attachmentOid = await attachment.upload()
      const result = await saveOperation(action,plan,executeAction,binding=>{
        attachment.confirm()
        markCommitted(binding)
      },committed)
      if ('item' in result && result.item == null) throw Error(t('반영되지 않았습니다.', 'No changes saved'))
    },
    onSuccess: () => {
      flow.clear()
      edits.clear()
      attachment.confirm()
      done()
    },
  })
  useEditGuard(isDirty || attachment.selected || save.isPending)
  const policy = pagePolicy(s.route, document.documentElement.dataset.pagePolicies)
  function changePage(move?: () => void) {
    if (!move || policy === 'block' || save.isPending) return
    if (policy === 'save') {
      // 검증 오류나 서버 거부 시 편집 창과 현재 페이지를 모두 유지한다.
      void handleSubmit(values => save.mutateAsync(values).then(move, () => undefined))()
      return
    }
    if (policy === 'confirm') {
      if (!mayLeave()) return
      close()
    }
    move()
  }
  if (invalid) return <div className="dialog-body"><ErrorText error={t('폼의 필수값과 입력 항목을 확인하세요.', 'Check the configured form fields.')}/></div>
  if (mode === 'get')
    return (
      <div className="dialog-body"><dl className="details">
        {w.entity === 'ShareHistory' && (
          <div>
            <dt>{t('버전 · 변경 필드', 'Versions · Changed fields')}</dt>
            <dd>
              <ErrorText error={history.error} />
              {delta && [delta.previousVersion ?? '—', '→', delta.version ?? '—', '·',
                Array.isArray(delta.fields) && delta.fields.length ? delta.fields.join(', ') : '—'].join(' ')}
            </dd>
          </div>
        )}
        {['ShareConfig','ShareGroup','LoginConfig','CtClient'].includes(w.entity) && (
          <div>
            <dt>{t('소유자 · 출처', 'Owner · Source')}</dt>
            <dd>{definition ? value(definition.owner) + ' · ' + value(definition.source) : w.entity + ' · DB'}</dd>
          </div>
        )}
        {staffBoard && <div>
          <dt>{t('접근 권한', 'Access')}</dt>
          <dd>{accessSummary(access, departments) || t('부서 미확인', 'Department not verified')}</dd>
        </div>}
        {fields[w.entity]
          .filter((f) => f.header || f.view)
          .map((f) => (
            <div key={f.name}>
              <dt>{label(f)}</dt>
              <dd>{format(row, f, w.entity, s.origin ?? s.route) || '—'}</dd>
            </div>
          ))}
      </dl></div>
    )
  const codes: Record<string, string> = {
    jobOid: 'JOB',
    positionOid: 'POSITION',
    gradeOid: 'GRADE',
    dutyOid: 'DUTY',
  }
  const subject = watch('subjectType')
  const target = (f: Field) =>
    f.name === 'userId' && w.entity === 'LoginUserInfo'
      ? 'HrUser'
      : f.name === 'condOid' && w.entity === 'AmPermSubjectCond'
        ? 'ShareCode'
        : f.name === 'subjectOid'
          ? subject === 'GROUP'
            ? 'HrGroup'
            : 'HrUser'
          : f.name === 'groupOid' && w.entity.startsWith('Corp')
            ? 'CorpGroup'
            : f.name === 'groupOid' && w.entity.startsWith('Am')
              ? 'ShareGroup'
              : reference[f.name]
  return (
    <form className="dialog-form" data-cm-crud={w.entity} onSubmit={flow.more?event=>{event.preventDefault();void advance()}:handleSubmit(v=>save.mutate(v),errors=>flow.locate(Object.keys(errors)))}>
      <div className="dialog-body">
      {flow.current && <div className="flex gap-3 items-center mb-3">
        <strong aria-live="polite">{flow.index+1} / {flow.path.length} · {flow.current.title}</strong>
        {flow.ready&&!isDirty&&<Button variant="outline" onClick={flow.resume}>{t('이어서 입력','Resume')}</Button>}
      </div>}
      {plan==='staged' && <p role="status" className="mb-3">{committed
        ? t('콘텐츠가 저장되었습니다. 분류 연결만 다시 시도할 수 있습니다.', 'Content saved. Retry the category link only.')+' '+value(committed.cntOid)
        : t('콘텐츠를 먼저 저장합니다. 분류 연결에 실패해도 콘텐츠가 남습니다.', 'Content is saved first and remains if the category link fails.')}</p>}
      {mode === 'delete' ? (
        <p className="mb-4">
          {caption(w.entity, row)} · {t('이 항목을 삭제할까요?', 'Delete this record?')}
        </p>
      ) : (
        <fieldset disabled={Boolean(committed)||save.isPending} className="min-w-0"><div className="form-grid">
          {attachment.field(save.isPending)}
          {w.entity === 'ShareConfig' && (
            <div className="span">
              <ErrorText error={settings.error} />
              <details open={mode === 'create'}>
                <summary>{t('모듈 설정과 적용 출처', 'Module settings and sources')}</summary>
                <div className="max-h-48 overflow-auto">
                  {settings.data?.list.map((item) => (
                    <div key={value(item.key)} className="p-2 border-b">
                      <strong>{value(item.key)}</strong> · {value(item.owner)} · {value(item.source)}
                      <div>
                        {t('현재값', 'Current')} {value(item.value) || '—'} · {t('기본값', 'Default')}{' '}
                        {value(item.defaultValue) || '—'} · {value(item.type)} · {value(item.policy)}
                        {item.min != null && ' ≥ ' + value(item.min)}
                        {item.max != null && ' ≤ ' + value(item.max)}
                      </div>
                      {mode === 'create' && item.owner === 'ShareConfig' && item.policy !== 'FIXED' && (
                        <button type="button" className="underline" onClick={() => {
                          setValue('configId', item.key, { shouldDirty: true })
                          setValue('configValue', item.value, { shouldDirty: true })
                        }}>{t('입력에 사용', 'Use this setting')}</button>
                      )}
                    </div>
                  ))}
                </div>
              </details>
            </div>
          )}
          {board && <BoardAccess values={access} editing={mode === 'update'} lookup={lookup} departments={departments}
            set={(key, v) => setValue(key, v, { shouldDirty: true })} />}
          {inputs
            .filter(f => !staffBoard || f.name === 'boardName')
            .filter(
              (f) =>
                f.type !== 'Hidden' &&
                !(
                  w.entity === 'ShareIpFilter' &&
                  w.kind === 'InputGrid' &&
                  ['entityType', 'entityOid'].includes(f.name)
                ) &&
                conditions?.states[f.name]?.visible !== false &&
                !(w.entity === 'HrGroup' && f.name === 'groupType' && fixed(s, w).groupType),
            )
            .map((field) => {
              const state = conditions?.states[field.name]
              const f = state ? {...field,required:state.required} : field
              const name = f.name,
                disabled = flow.skipped.has(name) || state?.enabled === false || state?.computed,
                locked =
                  mode === 'update' && (f.readonly || (name === 'userOid' && w.entity === 'HrGroupUser'))
              const setting = name === 'configValue' ? config : undefined
              const current = setting?.options ? value(watch(name)) : ''
              const props = {
                disabled,
                'aria-invalid': !!errors[name] && !disabled,
                'aria-required': !!f.required,
                'aria-describedby': errors[name] ? 'edit-error-' + name : undefined,
                ...register(name, {
                disabled:!!disabled,
                required: !disabled && f.required,
                setValueAs: raw => normalized(w.entity, name, raw),
                validate: (v, values) => {
                  if (disabled) return true
                  if (setting) {
                    const reason = configError(setting, value(v))
                    if (reason) return t(...reason)
                  }
                  if (w.entity === 'ShareConfig' && name === 'configValue' && value(values.configId).startsWith('ssx.')) {
                    const item = settings.data?.list.find((entry) => entry.key === values.configId)
                    return (item && acceptsSetting(item, value(v))) || t(
                      '등록된 설정의 소유자, 형식 및 제한을 확인하세요.',
                      'Check the registered owner, format, and limits.',
                    )
                  }
                  return !issue(w.entity,f,v)
                },
                onChange: () => {
                  if (changes[name]) change(previous => {
                    const remaining = { ...previous }
                    delete remaining[name]
                    return remaining
                  })
                  for (const [key, rule] of Object.entries(conditions?.states ?? {})) {
                    if (rule.resetOn === name) setValue(key, '')
                  }
                },
                maxLength: f.max || undefined,
                pattern: f.numeric ? /^\d+$/ : undefined,
              }) }
              const ref = target(f)
              const choices = setting?.options?.map(option => ({
                value: option.value, label: option.title, en: option.en,
              })) ?? (f.choices?.length
                ? f.choices
                : f.type === 'Switch'
                  ? [
                      { value: 'Y', label: '예', en: 'Yes' },
                      { value: 'N', label: '아니요', en: 'No' },
                    ]
                  : null)
              return (
                <div key={name} hidden={!!flow.current&&!flow.current.fields.includes(name)&&steps.some(step=>step.fields.includes(name))} className={(setting ? setting.kind === 'textarea' : f.type === 'Textarea') ? 'span' : ''}>
                  <label htmlFor={'edit-' + name}>
                    {board && name === 'boardType' ? t('공개 게시판 유형 코드', 'Public board type code') : label(f)} {f.required && <b aria-hidden className="text-red-500">*</b>}
                  </label>
                  {state?.computed ? (
                    <output id={'edit-' + name}>{value(conditions?.values[name])}</output>
                  ) : choices ? (
                    <select id={'edit-' + name} {...props}>
                      {setting && !choices.some(x => x.value === current) && (
                        <option value={current}>{current || '—'}</option>
                      )}
                      {!f.required && <option value="">—</option>}
                      {choices.map((x) => (
                        <option key={x.value} value={x.value}>
                          {t(x.label, x.en)}
                        </option>
                      ))}
                    </select>
                  ) : (setting ? setting.kind === 'textarea' : f.type === 'Textarea') ? (
                    <textarea rows={5} id={'edit-' + name} {...props} />
                  ) : (
                    <div className={ref && !locked ? 'picker-field flex' : 'flex gap-1'}>
                      <input
                        id={'edit-' + name}
                        {...props}
                        readOnly={locked}
                        inputMode={setting?.kind === 'digit' || setting?.valid?.digits ? 'numeric' :
                          setting?.kind === 'number' ? 'decimal' : undefined}
                        type={
                          /password|passwd/i.test(name)
                            ? 'password'
                            : f.type === 'DataPicker'
                              ? 'date'
                              : 'text'
                        }
                      />
                      {ref && !locked && !disabled && <Button onClick={() => setPicker(f)}>{t('선택', 'Select')}</Button>}
                    </div>
                  )}
                  {name === 'configInfo' && config?.invalid && (
                    <small role="status">{t('정보의 JSON 형식을 확인하세요. 설정값은 기본 입력란에 표시합니다.',
                      'Check the JSON format. The value is shown in the default text area.')}</small>
                  )}
                  {f.numeric && !state?.computed && <output htmlFor={'edit-'+name}>{format({[name]:watch(name)},f, w.entity, s.origin ?? s.route)}</output>}
                  {f.type==='DataPicker' && row[name]!=null && watch(name)===dateInput(row[name]) &&
                    <output htmlFor={'edit-'+name}>{format(row,f, w.entity, s.origin ?? s.route)}</output>}
                  {!disabled && mode === 'update' && w.entity==='ShareCode' && (name==='codeNote'||name==='sortOrder') && (
                    <Button onClick={()=>{
                      const clear=name==='codeNote'
                      change(previous=>({...previous,[name]:clear?'CLEAR':'DEFAULT'}))
                      setValue(name,clear?'':f.default,{shouldDirty:true,shouldValidate:true})
                    }}>{name==='codeNote'?t('설명 지우기','Clear note'):t('기본 순서로','Reset order')}</Button>
                  )}
                  {!disabled && errors[name] && (
                    <small id={'edit-error-' + name} role="alert" className="text-red-600">
                      {label(f)} · {errors[name]?.type === 'required'
                        ? t('필수 입력입니다.', 'Required.')
                        : errors[name]?.type === 'maxLength'
                          ? t(f.max + '자 이내로 입력하세요.', 'Limit to ' + f.max + ' characters.')
                          : value(errors[name]?.message) || t('유효한 정수를 입력하세요.', 'Enter a valid integer.')}
                    </small>
                  )}
                </div>
              )
            })}
        </div></fieldset>
      )}
      {picker && (
        <Picker
          entity={target(picker)}
          code={picker.name === 'condOid' ? value(watch('condType')) : codes[picker.name]}
          multiple={w.entity === 'AmPermHashList'}
          choose={(item) => {
            if (picker.name === 'subjectOid') setValue('subjectName', caption(target(picker), item))
            if (picker.name === 'condOid') setValue('condName', item.codeName)
            if (w.entity === 'CorpSchema' && picker.name === 'compOid') {
              setValue('oid', item.oid)
              setValue('schemaTitle', item.compName)
            }
            if (w.entity === 'LoginUserInfo' && picker.name === 'userId') {
              setValue('oid', item.oid)
              if (item.userEmail) setValue('userEmail', item.userEmail)
            }
            setValue(picker.name, picker.name === 'userId' ? item.userId : item.oid, {
              shouldDirty: true,
              shouldValidate: true,
            })
            setPicker(undefined)
          }}
          close={() => setPicker(undefined)}
        />
      )}
      {draft && !committed && mode !== 'delete' && (
        <DraftBar policy={draft} lookup={w.operations.get} page={s.origin ?? s.route} row={row} control={control} setValue={setValue}
          dirty={isDirty} pending={save.isPending} />
      )}
      <ErrorText error={save.error} />
      {page && !flow.current && isDirty && (mode === 'create' || mode === 'update') && (
        <nav className="flex flex-wrap gap-2 items-center mt-4" aria-label={t('목록 페이지', 'List page')}>
          <Button disabled={!page.previous || policy === 'block' || save.isPending}
            onClick={() => changePage(page.previous)}>
            {policy === 'save' ? t('저장 후 이전 페이지', 'Save and go back') : t('이전 페이지', 'Previous page')}
          </Button>
          <span>{page.index + 1}</span>
          <Button disabled={!page.next || policy === 'block' || save.isPending}
            onClick={() => changePage(page.next)}>
            {policy === 'save' ? t('저장 후 다음 페이지', 'Save and continue') : t('다음 페이지', 'Next page')}
          </Button>
          {policy === 'block' && <small>{t('먼저 저장하거나 취소하세요.', 'Save or cancel first.')}</small>}
          {policy === 'keep' && <small>{t('현재 편집 항목을 유지합니다.', 'The current edit stays open.')}</small>}
        </nav>
      )}
      </div>
      <footer className="dialog-actions flex flex-wrap gap-2 justify-end">
        {edits.enabled && <>
          <Button variant="outline" disabled={!edits.back||save.isPending} onClick={()=>edits.move(-1)}>{t('실행 취소','Undo')}</Button>
          <Button variant="outline" disabled={!edits.forward||save.isPending} onClick={()=>edits.move(1)}>{t('다시 실행','Redo')}</Button>
        </>}
        {mode !== 'delete' && !committed && (w.entity === 'CmsContent' || w.entity === 'CmsContentBoard') && (
          <Preview values={getValues} disabled={save.isPending}
            oid={w.entity === 'CmsContentBoard' ? row.cntOid : row.oid}
            boardOid={w.entity === 'CmsContentBoard' ? defaults.boardOid : undefined} />
        )}
        {mode !== 'delete' && !committed && (isDirty || attachment.selected) && (
          <Button disabled={save.isPending} onClick={() => { flow.clear(); edits.clear(); reset(); change({}); attachment.reset(); save.reset() }}>
            {t('원래대로', 'Reset')}
          </Button>
        )}
        <Button disabled={save.isPending} onClick={() => mayLeave() && close()}>
          {message('action.cancel')}
        </Button>
        {flow.current && <>
          <Button variant="outline" disabled={!flow.index||save.isPending} onClick={()=>flow.go(flow.index-1)}>{t('이전 단계','Previous step')}</Button>
          <Button variant="outline" disabled={!flow.canPause||save.isPending||!!committed||attachment.selected} onClick={()=>flow.pause(close)}>{t('중단','Pause')}</Button>
        </>}
        {flow.more ? <Button type="submit">{t('다음 단계','Next step')}</Button> :
        <Button type="submit" variant={mode === 'delete' ? 'danger' : 'default'} disabled={save.isPending || (staffBoard && !accessSummary(access, departments))}>
          {committed ? t('분류 연결 재시도','Retry category link') : mode === 'delete' ? message('action.delete') : message('action.save')}
        </Button>}
      </footer>
    </form>
  )
}
