'use strict';
const $=id=>document.getElementById(id);
let hoteles=[],pisos=[],habitaciones=[],csrfToken=null,csrfHeader='X-CSRF-TOKEN',carga=0,ocupado=false;
function hotelId(){return Number($('hotel-actual').value)||null;}
function mensaje(texto,error=false){$('mensaje').textContent=texto;$('mensaje').classList.toggle('error',error);}
function opcion(texto,valor){const o=document.createElement('option');o.textContent=texto;o.value=valor;return o;}
function celda(tr,valor){const td=document.createElement('td');td.textContent=valor;tr.append(td);}
function vacio(tabla,columnas,texto){const tr=document.createElement('tr'),td=document.createElement('td');td.colSpan=columnas;td.textContent=texto;tr.append(td);tabla.append(tr);}
function acciones(tr,editar,eliminar){const td=document.createElement('td'),wrap=document.createElement('div');wrap.className='row-actions';for(const [text,fn,style] of [['Editar',editar,''],['Eliminar',eliminar,'danger']]){const b=document.createElement('button');b.type='button';b.textContent=text;b.className=style;b.addEventListener('click',fn);wrap.append(b);}td.append(wrap);tr.append(td);}
async function solicitud(url,method='GET',data){
 const headers={};if(data!==undefined)headers['Content-Type']='application/json';if(csrfToken&&!['GET','HEAD'].includes(method))headers[csrfHeader]=csrfToken;
 const r=await fetch(url,{method,credentials:'same-origin',headers,body:data===undefined?undefined:JSON.stringify(data)});
 if(r.status===401){location.href='/login.html';throw Error('La sesión terminó.');}
 if(r.status===403)throw Error('Operación rechazada: vuelve a iniciar sesión o revisa tus permisos.');
 if(!r.ok){const e=await r.json().catch(()=>({}));throw Error(e.detail||e.message||('Error HTTP '+r.status));}
 return r.status===204||url==='/logout'?null:r.json();
}
function botones(){for(const id of ['save-hotel','save-floor','save-room','refresh','hotel-actual','logout','cancel-hotel','cancel-floor','cancel-room'])$(id).disabled=ocupado;
 $('save-floor').disabled=ocupado||!hotelId();$('save-room').disabled=ocupado||!hotelId()||!pisos.length;
 document.querySelectorAll('.row-actions button').forEach(b=>b.disabled=ocupado);
 if(typeof coreBotones==='function')coreBotones();
}
function limpiar(){ $('formulario').reset();$('id').value='';$('save-room').textContent='Guardar habitación';$('tipo').querySelectorAll('[data-legacy]').forEach(o=>o.remove()); }
function limpiarPiso(){ $('form-piso').reset();$('piso-id').value='';$('save-floor').textContent='Guardar piso'; }
function limpiarHotel(){ $('form-hotel').reset();$('hotel-id').value='';$('save-hotel').textContent='Guardar hotel'; }
function render(){
 const actual=hoteles.find(h=>h.id===hotelId());$('hotel-contexto').textContent=actual?actual.nombre+' · '+actual.ciudad+' · '+actual.direccion:'Registra o selecciona un hotel.';
 $('hotel-help').hidden=hoteles.length>0;
 const ht=$('tabla-hoteles');ht.replaceChildren();hoteles.forEach(h=>{const tr=document.createElement('tr');[h.nombre,h.direccion,h.ciudad].forEach(v=>celda(tr,v));acciones(tr,()=>editarHotel(h),()=>eliminarHotel(h));ht.append(tr);});if(!hoteles.length)vacio(ht,4,'No hay hoteles registrados.');
 const selected=$('piso').value;$('piso').replaceChildren(opcion(pisos.length?'Selecciona el piso':'No hay pisos en este hotel',''));pisos.forEach(p=>$('piso').append(opcion(p.nombre,String(p.id))));if(pisos.some(p=>String(p.id)===selected))$('piso').value=selected;
 $('piso-help').hidden=!!hotelId()&&pisos.length>0;
 const pt=$('tabla-pisos');pt.replaceChildren();pisos.forEach(p=>{const tr=document.createElement('tr');celda(tr,p.nombre);acciones(tr,()=>editarPiso(p),()=>eliminarPiso(p));pt.append(tr);});if(!pisos.length)vacio(pt,2,'No hay pisos en el hotel seleccionado.');
 $('total').textContent=habitaciones.length;$('plazas').textContent=habitaciones.reduce((s,h)=>s+(h.capacidad||0),0);$('mantenimiento').textContent=habitaciones.filter(h=>h.estadoOperativo==='MANTENIMIENTO').length;
 const pendientes=habitaciones.filter(h=>!h.piso||h.capacidad==null||!h.estadoOperativo).length;$('pendientes').textContent=pendientes;$('legacy-note').hidden=!pendientes;
 const rt=$('tabla');rt.replaceChildren();habitaciones.forEach(h=>{const tr=document.createElement('tr');[h.numero,h.tipo,h.capacidad??'Por configurar',h.piso?.nombre??'Sin asignar',new Intl.NumberFormat('es-EC',{style:'currency',currency:'USD'}).format(h.precio),h.estadoOperativo==='HABILITADA'?'Habilitada':h.estadoOperativo==='MANTENIMIENTO'?'Mantenimiento':'Por configurar',h.disponible?'Disponible':'Ocupada'].forEach(v=>celda(tr,v));acciones(tr,()=>editarHabitacion(h),()=>eliminarHabitacion(h));rt.append(tr);});if(!habitaciones.length)vacio(rt,8,'No hay habitaciones en el hotel seleccionado.');botones();
}
async function cargarDetalle(){
 const version=++carga,id=hotelId();pisos=[];habitaciones=[];render();if(!id)return;
 try{const datos=await Promise.all([solicitud('/api/pisos?hotelId='+id),solicitud('/api/habitaciones?hotelId='+id)]);if(version!==carga||hotelId()!==id)return;pisos=datos[0];habitaciones=datos[1];render();
 document.dispatchEvent(new Event('catalogo-actualizado'));}
 catch(e){if(version===carga)throw e;}
}
async function cargar(preferido=hotelId()){
 hoteles=await solicitud('/api/hoteles');
 document.dispatchEvent(new CustomEvent('hoteles-cargados',{detail:hoteles}));$('hotel-actual').replaceChildren(opcion('Selecciona un hotel',''));
 hoteles.forEach(h=>$('hotel-actual').append(opcion(h.nombre+' · '+h.ciudad,String(h.id))));
 $('hotel-actual').value=String(hoteles.some(h=>h.id===preferido)?preferido:hoteles[0]?.id||'');await cargarDetalle();
}
async function operacion(fn){if(ocupado)return;ocupado=true;botones();try{await fn();}catch(e){mensaje(e.message,true);}finally{ocupado=false;botones();}}
function editarHotel(h){if(ocupado)return;$('hotel-id').value=h.id;$('hotel-nombre').value=h.nombre;$('hotel-direccion').value=h.direccion;$('hotel-ciudad').value=h.ciudad;$('save-hotel').textContent='Guardar cambios';$('hoteles').scrollIntoView({behavior:'smooth'});}
function editarPiso(p){if(ocupado)return;$('piso-id').value=p.id;$('piso-nombre').value=p.nombre;$('save-floor').textContent='Guardar cambios';$('pisos').scrollIntoView({behavior:'smooth'});}
function editarHabitacion(h){if(ocupado)return;limpiar();$('id').value=h.id;$('numero').value=h.numero;if(![...$('tipo').options].some(o=>o.value===h.tipo)){const o=opcion(h.tipo,h.tipo);o.dataset.legacy='true';$('tipo').append(o);} $('tipo').value=h.tipo;$('capacidad').value=h.capacidad??'';$('piso').value=h.piso?String(h.piso.id):'';$('precio').value=h.precio;$('estadoOperativo').value=h.estadoOperativo??'';$('disponible').value=String(h.disponible);$('save-room').textContent='Guardar cambios';$('habitaciones').scrollIntoView({behavior:'smooth'});}
function eliminarHotel(h){if(ocupado||!confirm('¿Eliminar el hotel '+h.nombre+'?'))return;operacion(async()=>{await solicitud('/api/hoteles/'+h.id,'DELETE');limpiarHotel();limpiar();limpiarPiso();await cargar();mensaje('Hotel eliminado.');});}
function eliminarPiso(p){if(ocupado||!confirm('¿Eliminar el piso '+p.nombre+'?'))return;operacion(async()=>{await solicitud('/api/pisos/'+p.id,'DELETE');limpiarPiso();await cargarDetalle();mensaje('Piso eliminado.');});}
function eliminarHabitacion(h){if(ocupado||!confirm('¿Eliminar la habitación '+h.numero+'?'))return;operacion(async()=>{await solicitud('/api/habitaciones/'+h.id,'DELETE');limpiar();await cargarDetalle();mensaje('Habitación eliminada.');});}
$('form-hotel').addEventListener('submit',e=>{e.preventDefault();operacion(async()=>{const id=$('hotel-id').value;const h=await solicitud('/api/hoteles'+(id?'/'+id:''),id?'PUT':'POST',{nombre:$('hotel-nombre').value,direccion:$('hotel-direccion').value,ciudad:$('hotel-ciudad').value});limpiarHotel();limpiar();limpiarPiso();await cargar(h.id);mensaje(id?'Hotel actualizado.':'Hotel creado; ya puedes registrar sus pisos.');});});
$('form-piso').addEventListener('submit',e=>{e.preventDefault();operacion(async()=>{if(!hotelId())throw Error('Selecciona un hotel.');const id=$('piso-id').value;await solicitud('/api/pisos'+(id?'/'+id:''),id?'PUT':'POST',{nombre:$('piso-nombre').value,hotelId:hotelId()});limpiarPiso();await cargarDetalle();mensaje(id?'Piso actualizado.':'Piso creado en el hotel seleccionado.');});});
$('formulario').addEventListener('submit',e=>{e.preventDefault();operacion(async()=>{if(!hotelId())throw Error('Selecciona un hotel.');const id=$('id').value;await solicitud('/api/habitaciones'+(id?'/'+id:''),id?'PUT':'POST',{numero:Number($('numero').value),tipo:$('tipo').value,precio:Number($('precio').value),capacidad:Number($('capacidad').value),disponible:$('disponible').value==='true',hotelId:hotelId(),pisoId:Number($('piso').value),estadoOperativo:$('estadoOperativo').value});limpiar();await cargarDetalle();mensaje(id?'Habitación actualizada.':'Habitación creada.');});});
$('hotel-actual').addEventListener('change',()=>{limpiar();limpiarPiso();mensaje('');cargarDetalle().catch(e=>mensaje(e.message,true));});
$('refresh').addEventListener('click',()=>operacion(async()=>{limpiar();limpiarPiso();await cargar();mensaje('Datos actualizados.');}));
$('cancel-hotel').addEventListener('click',limpiarHotel);$('cancel-floor').addEventListener('click',limpiarPiso);$('cancel-room').addEventListener('click',limpiar);
$('logout').addEventListener('click',()=>operacion(async()=>{await solicitud('/logout','POST');location.href='/login.html?logout';}));
(async()=>{try{const t=await solicitud('/api/csrf');csrfToken=t.token;csrfHeader=t.headerName;await cargar();}catch(e){mensaje(e.message,true);}})();
