'use strict';
let corePropuesta=null,coreClave=null,reservaPagina=0,reservaCantidad=0,coreListaHoteles=[],coreListadoVersion=0;
const coreDinero=n=>new Intl.NumberFormat('es-EC',{style:'currency',currency:'USD'}).format(n);
function coreBotones(){
 const listo=!!csrfToken&&coreListaHoteles.length>0;
 ['core-buscar','core-capacidad'].forEach(id=>$(id).disabled=ocupado||!listo);
 $('core-confirmar').disabled=ocupado||!corePropuesta||!$('core-grupo').value.trim();
 $('core-descartar').disabled=ocupado;
 document.querySelectorAll('[data-cancelar-reserva]').forEach(b=>b.disabled=ocupado);
 document.querySelectorAll('#core input,#core select,#reservas select').forEach(e=>e.disabled=ocupado);
 $('reserva-actualizar').disabled=ocupado||!csrfToken;
 $('reserva-anterior').disabled=ocupado||reservaPagina===0;
 $('reserva-siguiente').disabled=ocupado||reservaCantidad<50;
}
function coreLimpiar(){corePropuesta=null;coreClave=null;$('core-resultado').replaceChildren();$('core-confirmacion').hidden=true;coreBotones();}
function coreTexto(contenedor,texto,clase=''){const p=document.createElement('p');p.textContent=texto;p.className=clase;contenedor.append(p);}
function coreActualizarHoteles(lista){
 coreListaHoteles=lista;
 for(const id of ['core-hotel','reserva-hotel']){const actual=$(id).value;$(id).replaceChildren(opcion(id==='core-hotel'?'Comparar todos los hoteles':'Todos los hoteles',''));lista.forEach(h=>$(id).append(opcion(h.nombre+' · '+h.ciudad,String(h.id))));if(lista.some(h=>String(h.id)===actual))$(id).value=actual;}
 coreLimpiar();$('core-capacidad-resultado').replaceChildren();
}
function coreFechas(){const entrada=$('core-entrada').value,salida=$('core-salida').value;if(!entrada||!salida)throw Error('Selecciona entrada y salida.');if(salida<=entrada)throw Error('La salida debe ser posterior a la entrada.');return {fechaEntrada:entrada,fechaSalida:salida};}
function coreMostrar(p){
 const contenedor=$('core-resultado');contenedor.replaceChildren();coreTexto(contenedor,p.mensaje);
 if(!p.encontrada){coreTexto(contenedor,'Capacidad disponible entre los hoteles consultados: '+p.capacidadDisponible+' plazas.');return;}
 coreTexto(contenedor,p.cantidadHoteles+' hotel(es) · '+p.habitaciones.length+' habitación(es) · '+p.capacidadAsignada+' plazas · '+p.plazasSobrantes+' sobrantes','core-summary');
 coreTexto(contenedor,p.noches+' noche(s) · '+coreDinero(p.precioNoche)+' por noche · Total '+coreDinero(p.totalEstancia));
 const tabla=document.createElement('table'),thead=document.createElement('thead'),cabecera=document.createElement('tr');
 for(const nombre of ['Hotel','Piso','Habitación','Plazas','Tarifa/noche']){const th=document.createElement('th');th.textContent=nombre;cabecera.append(th);}thead.append(cabecera);tabla.append(thead);const tbody=document.createElement('tbody');
 p.habitaciones.forEach(h=>{const tr=document.createElement('tr');[h.hotel,h.piso,h.numero,h.capacidad,coreDinero(h.precioNoche)].forEach(v=>celda(tr,v));tbody.append(tr);});tabla.append(tbody);const wrap=document.createElement('div');wrap.className='table-wrap';wrap.append(tabla);contenedor.append(wrap);
 $('core-confirmacion').hidden=false;
}
$('form-asignacion').addEventListener('submit',e=>{e.preventDefault();operacion(async()=>{
 coreLimpiar();const fechas=coreFechas();const p=await solicitud('/api/asignaciones/proponer','POST',{...fechas,cantidadHuespedes:Number($('core-huespedes').value),hotelId:Number($('core-hotel').value)||null,permitirVariosHoteles:$('core-varios').checked});
 if(p.encontrada){corePropuesta=p;coreClave=crypto.randomUUID();}coreMostrar(p);
});});
$('core-confirmar').addEventListener('click',()=>operacion(async()=>{
 if(!corePropuesta)throw Error('Busca una propuesta primero.');const nombre=$('core-grupo').value.trim();if(!nombre)throw Error('Escribe el nombre del grupo.');
 const p=corePropuesta;const r=await solicitud('/api/reservas','POST',{claveConfirmacion:coreClave,nombreGrupo:nombre,fechaEntrada:p.fechaEntrada,fechaSalida:p.fechaSalida,cantidadHuespedes:p.cantidadHuespedes,permitirVariosHoteles:p.permitirVariosHoteles,habitacionIds:p.habitaciones.map(h=>h.id),precioCotizadoNoche:p.precioNoche});
 coreLimpiar();$('core-capacidad-resultado').replaceChildren();reservaPagina=0;await coreCargarReservas();mensaje(r.estado==='CANCELADA'?'Esta confirmación corresponde a una reserva cancelada. Busca una propuesta nueva.':'Reserva #'+r.id+' confirmada. Habitaciones apartadas para esas fechas.');
}));
$('core-descartar').addEventListener('click',coreLimpiar);
$('core-grupo').addEventListener('input',coreBotones);
for(const id of ['core-hotel','core-entrada','core-salida','core-huespedes','core-varios'])$(id).addEventListener('input',()=>{coreLimpiar();$('core-capacidad-resultado').replaceChildren();});
$('core-capacidad').addEventListener('click',()=>operacion(async()=>{
 const fechas=coreFechas(),id=Number($('core-hotel').value);if(!id)throw Error('Selecciona un hotel específico para consultar su capacidad.');const query=new URLSearchParams({hotelId:id,entrada:fechas.fechaEntrada,salida:fechas.fechaSalida});const c=await solicitud('/api/capacidad?'+query);
 const target=$('core-capacidad-resultado');target.replaceChildren();coreTexto(target,'Plazas habilitadas: '+c.capacidadHabilitada+' · Comprometidas por reservas: '+c.capacidadComprometida+' · No disponibles manualmente: '+c.capacidadNoDisponibleManual+' · Disponibles todo el periodo: '+c.capacidadDisponible,'core-summary');coreTexto(target,'Habitaciones disponibles: '+c.habitacionesDisponibles+'. Las de mantenimiento o con datos pendientes se excluyen.');
}));
async function coreCargarReservas(){
 const version=++coreListadoVersion;const query=new URLSearchParams({pagina:reservaPagina});if($('reserva-hotel').value)query.set('hotelId',$('reserva-hotel').value);
 const lista=await solicitud('/api/reservas?'+query);if(version!==coreListadoVersion)return;reservaCantidad=lista.length;const tabla=$('tabla-reservas');tabla.replaceChildren();
 lista.forEach(r=>{const tr=document.createElement('tr');[r.id+' · '+r.nombreGrupo,r.fechaEntrada+' → '+r.fechaSalida,r.cantidadHuespedes+' / '+r.capacidadAsignada,r.habitaciones.map(h=>h.hotel+' #'+h.numero).join(', '),coreDinero(r.totalEstancia),r.estado].forEach(v=>celda(tr,v));const td=document.createElement('td');if(r.estado==='ACTIVA'){
 const b=document.createElement('button');b.type='button';b.textContent='Cancelar reserva';b.className='danger';b.dataset.cancelarReserva='true';b.addEventListener('click',()=>{if(ocupado||!confirm('¿Cancelar la reserva #'+r.id+'? Se liberarán sus habitaciones.'))return;operacion(async()=>{await solicitud('/api/reservas/'+r.id+'/cancelar','POST');coreLimpiar();$('core-capacidad-resultado').replaceChildren();await coreCargarReservas();mensaje('Reserva cancelada. Se conserva su historial.');});});td.append(b);
 }tr.append(td);tabla.append(tr);});if(!lista.length)vacio(tabla,7,'No hay reservas en esta página.');$('reserva-pagina').textContent='Página '+(reservaPagina+1);coreBotones();
}
$('reserva-actualizar').addEventListener('click',()=>operacion(coreCargarReservas));
$('reserva-hotel').addEventListener('change',()=>{reservaPagina=0;operacion(coreCargarReservas);});
$('reserva-anterior').addEventListener('click',()=>operacion(async()=>{if(reservaPagina>0)reservaPagina--;await coreCargarReservas();}));
$('reserva-siguiente').addEventListener('click',()=>operacion(async()=>{reservaPagina++;await coreCargarReservas();}));
document.addEventListener('hoteles-cargados',e=>coreActualizarHoteles(e.detail));
document.addEventListener('catalogo-actualizado',()=>{coreLimpiar();$('core-capacidad-resultado').replaceChildren();});
coreBotones();coreCargarReservas().catch(e=>mensaje(e.message,true));if(hoteles.length)coreActualizarHoteles(hoteles);
