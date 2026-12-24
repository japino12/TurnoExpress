const {test}=require('node:test');
const assert=require('node:assert/strict');
const fs=require('node:fs');
const vm=require('node:vm');
const path=require('node:path');

function browserless(fetch=async()=>{throw Error('No se esperaba una solicitud');}){
  const source=fs.readFileSync(path.join(__dirname,'../../main/resources/static/turnoexpress.js'),'utf8');
  const stub={addEventListener(){}};
  const context=vm.createContext({document:{getElementById:()=>stub,querySelectorAll:()=>[]},window:stub,fetch,URLSearchParams});
  // El inicio del documento requiere un navegador; las funciones se prueban de manera aislada.
  vm.runInContext(source.replace(/\(async\(\)=>\{await loadSession\(\);showView\(\);loadBusinesses\(\);\}\)\(\);\s*$/,''),context);
  return context;
}
test('intervalos: descansos, límites y solapamientos',()=>{
  const ctx=browserless();const valid=intervals=>ctx.validateIntervals(intervals);
  assert.equal(valid([]),true);
  assert.equal(valid([{inicio:'13:00',fin:'17:00'},{inicio:'09:00',fin:'12:00'}]),true);
  assert.equal(valid([{inicio:'09:00',fin:'12:00'},{inicio:'12:00',fin:'13:00'}]),true);
  assert.equal(valid([{inicio:'09:00',fin:'12:00'},{inicio:'11:00',fin:'13:00'}]),false);
  assert.equal(valid([{inicio:'19:00',fin:'07:00'}]),false);
  assert.equal(valid([{inicio:'99:00',fin:'99:30'}]),false);
  assert.equal(valid(Array(11).fill({inicio:'09:00',fin:'10:00'})),false);
});
test('paginación de asignaciones usa servicioId y no id',async()=>{
  const requests=[];const ctx=browserless(async url=>{requests.push(url);const list=requests.length===1?Array.from({length:50},(_,i)=>({servicioId:i+1,activo:true})):[{servicioId:51,activo:false}];return{ok:true,status:200,json:async()=>list};});
  const list=await ctx.loadAll('/api/mis-negocios/1/empleados/2/servicios','servicioId');
  assert.equal(list.length,51);assert.equal(list[50].servicioId,51);
  assert.match(requests[1],/despuesDe=50$/);
});
test('paginación inválida no continúa indefinidamente',async()=>{
  const ctx=browserless(async()=>({ok:true,status:200,json:async()=>Array(50).fill({servicioId:0})}));
  await assert.rejects(ctx.loadAll('/api/mis-negocios/1/empleados/2/servicios','servicioId'),/paginación/);
});
test('clasifica próximas citas y conserva cancelaciones en historial',()=>{
  const ctx=browserless(), ahora=Date.parse('2026-12-25T20:00:00Z');
  assert.equal(ctx.isUpcoming({estado:'confirmada',finUtc:'2026-12-25T20:30:00Z'},ahora),true);
  assert.equal(ctx.isUpcoming({estado:'confirmada',finUtc:'2026-12-25T20:00:00Z'},ahora),false);
  assert.equal(ctx.isUpcoming({estado:'cancelada',finUtc:'2026-12-26T20:00:00Z'},ahora),false);
  assert.equal(ctx.zoneLabel('America/Bogota'),'Hora de Colombia');
});
