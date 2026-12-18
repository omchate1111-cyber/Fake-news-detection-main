/* HealthAI frontend integration — local development, no simulated medical results. */
document.addEventListener('DOMContentLoaded', () => {
  'use strict';
  const API = location.protocol === 'file:' || ['5500','63342'].includes(location.port) ? 'http://localhost:8080/api' : '/api';
  const $ = id => document.getElementById(id);
  const all = (q, base = document) => [...base.querySelectorAll(q)];
  const value = id => $(id).value.trim();
  const set = (id, text) => { const el = $(id); if (el) el.textContent = text ?? '—'; };
  const show = (id, yes = true) => { $(id).hidden = !yes; };
  const on = (id, event, fn) => $(id).addEventListener(event, fn);
  const setStatus = (id, message, error = false) => {
    set(id, message); $(id).classList.toggle('is-error', error);
  };
  const msg = e => e.message || 'Something went wrong. Try again.';
  const newNode = (tag, text, className) => {
    const el = document.createElement(tag); if (text != null) el.textContent = text;
    if (className) el.className = className; return el;
  };
  function action(label, handler, primary = false) {
    const b = newNode('button', label, primary ? 'btn-primary' : 'btn-secondary');
    b.type = 'button'; b.addEventListener('click', handler); return b;
  }
  function fillList(id, items, render, empty = 'No entries yet.') {
    const root = $(id); root.replaceChildren();
    if (!items.length) root.append(newNode('p', empty, 'integration-note'));
    else items.forEach(item => root.append(render(item)));
  }
  function card(title, detail) {
    const box = newNode('div', null, 'premium-card integration-item');
    box.append(newNode('h4', title), newNode('p', detail || '')); return box;
  }
  function fmtDate(raw) {
    if (!raw) return '—';
    const date = new Date(raw); return Number.isNaN(date.valueOf()) ? String(raw) : date.toLocaleString();
  }
  // Medicine schedules and appointment times follow backend HEALTH_ZONE (default Asia/Kolkata).
  const today = () => indiaLocalTime().slice(0,10);
  const indiaLocalTime = () => {
    const p = new Intl.DateTimeFormat('en-CA', {timeZone:'Asia/Kolkata',year:'numeric',month:'2-digit',day:'2-digit',hour:'2-digit',minute:'2-digit',hourCycle:'h23'}).formatToParts(new Date());
    const get = type => p.find(x => x.type === type).value;
    return `${get('year')}-${get('month')}-${get('day')}T${get('hour')}:${get('minute')}`;
  };
  const safeId = id => encodeURIComponent(String(id));
  // JWT is session scoped; remove the old prototype's persistent bearer token.
  localStorage.removeItem('token');
  let token = sessionStorage.getItem('healthai.token');
  let generation = 0, currentScreen = 'screen-splash';
  let profile = null, dashboard = null, medicineEditId = null, recordCategory = '';
  let hospital = null, hospitalPosition = null, symptomResult = null, selectedDoctor = null;
  let appointmentEditId = null, recordRequest = 0;
  const publicScreens = new Set(['screen-splash','screen-onboarding','screen-login']);
  const requests = new Set();

  function clearPrivateData() {
    profile = dashboard = hospital = hospitalPosition = symptomResult = selectedDoctor = null;
    medicineEditId = appointmentEditId = null; recordCategory = '';
    stopBluetooth(); resetDesktopReminders(); analyticsData=null; set('analytics-metric-summary','No saved measurements.');
    for(const id of ['analytics-doses','analytics-appointments']) $(id).replaceChildren();
    $('analytics-canvas').getContext('2d')?.clearRect(0,0,$('analytics-canvas').width,$('analytics-canvas').height);
    $('symptom-consent').checked=false; $('wizard-severity-slider').value='6'; updateSeverityLabel();
    for (const id of ['dashboard-upcoming','dashboard-notifications','dashboard-recent-records','record-list','medicine-list','medicine-history','hospital-results','doctor-list','appointment-list','provider-list','device-list','metric-list','symptom-history','sos-history']) $(id).replaceChildren();
    for (const id of ['dashboard-user-name','dashboard-user-initials','dashboard-appointments-count','dashboard-records-count','dashboard-reminders-count','profile-name','profile-age','profile-email','profile-phone','profile-blood-group','profile-allergies','profile-conditions','profile-dob','profile-emergency-name','profile-emergency-phone','hospital-detail-name','hospital-detail-address','hospital-detail-phone','sos-contact','analytics-summary']) set(id,'—');
    set('symptom-guidance','No check submitted.'); set('symptom-result-mode',''); set('provider-name','');
    for (const form of all('form')) form.reset();
    for (const id of ['profile-form','register-form','record-form','medicine-form','measurements-panel','hospital-detail-map','sos-contact-call','provider-panel']) show(id,false);
    $('sos-contact-call').removeAttribute('href'); resetSosDraft(); $('sos-purpose').value='DRILL'; $('hospital-detail-map').removeAttribute('href');
    for (const id of ['analysis-search-input','symptom-duration','doctor-query','record-search']) $(id).value = '';
    all('.symptom-box-item.selected').forEach(el => el.classList.remove('selected'));
    all('.integration-status').forEach(el => {el.textContent = ''; el.classList.remove('is-error');});
    setSidebar('Signed out','', '—');
  }
  function setSidebar(name,email,initials) {
    document.querySelector('.sidebar-user-info .user-name').textContent = name;
    document.querySelector('.sidebar-user-info .user-email').textContent = email;
    document.querySelector('.sidebar-user-avatar').textContent = initials;
  }
  function logoutLocal(message = '') {
    generation++; token = null; sessionStorage.removeItem('healthai.token');
    wizardStep=1; renderWizard();
    requests.forEach(c => c.abort()); requests.clear();
    clearPrivateData(); show('login-form'); routeToScreen('screen-login');
    if (message) setStatus('login-status',message);
  }
  async function api(path, {method='GET',body,auth=true,blob=false,timeoutMs=25000} = {}) {
    if (auth && !token) throw new Error('Please sign in first.');
    const epoch = generation, sentToken = token;
    const controller = new AbortController(); requests.add(controller);
    const timeout = setTimeout(() => controller.abort(), timeoutMs);
    const headers = {};
    if (auth) headers.Authorization = 'Bearer ' + sentToken;
    if (body != null && !(body instanceof FormData)) {headers['Content-Type']='application/json'; body=JSON.stringify(body);}
    try {
      const res = await fetch(API + path, {method,body,headers,cache:'no-store',signal:controller.signal});
      if (epoch !== generation) throw new Error('Session changed.');
      if (res.status === 401 && auth) {
        logoutLocal('Session expired or invalid. Please sign in again.');
        throw new Error('Session expired.');
      }
      if (!res.ok) {
        const data = await res.json().catch(() => ({}));
        throw new Error(data.message || `Request failed (HTTP ${res.status})`);
      }
      if (res.status === 204) return null;
      const data = blob ? await res.blob() : await res.json();
      if (epoch !== generation) throw new Error('Session changed.');
      return data;
    } catch (e) {
      if (e.name === 'AbortError') throw new Error('Request cancelled or timed out.');
      if (e instanceof TypeError) throw new Error('Cannot reach the backend. Check that Spring Boot is running and CORS allows this frontend.');
      throw e;
    } finally {clearTimeout(timeout);requests.delete(controller);}
  }
  function routeToScreen(screen) {
    if (!publicScreens.has(screen) && !token) {screen='screen-login';}
    if (!$(screen)) return;
    if(currentScreen==='screen-emergency-sos'&&screen!==currentScreen){resetSosDraft();$('sos-purpose').value='DRILL';}
    if(currentScreen==='screen-dashboard'&&screen!==currentScreen){stopBluetooth();}
    currentScreen = screen;
    all('.mobile-screen').forEach(el => el.classList.toggle('active',el.id === screen));
    all('.tab-btn').forEach(el => el.classList.toggle('active',el.dataset.tab === screen));
    document.body.classList.toggle('signed-out',!token);
    switch (screen) {
      case 'screen-dashboard': loadDashboard(); break;
      case 'screen-user-profile': loadProfile(); break;
      case 'screen-medical-records': loadRecords(); break;
      case 'screen-medicine-reminder': loadMedicine(); break;
      case 'screen-appointment-booking': loadAppointments(); break;
      case 'screen-doctor-profile': loadDoctors(); break;
      case 'screen-symptom-results': loadSymptomHistory(); break;
      case 'screen-emergency-sos': loadEmergency(); break;
    }
  }
  all('[data-tab]').forEach(el => {
    el.setAttribute('role','button'); el.tabIndex=0;
    el.addEventListener('click',()=>routeToScreen(el.dataset.tab));
    el.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();routeToScreen(el.dataset.tab);}});
  });
  all('[data-back]').forEach(el => el.addEventListener('click',()=>routeToScreen(el.dataset.back)));
  const nav = {'dash-to-profile':'screen-user-profile','btn-care-symptoms':'screen-symptom-analysis','btn-care-hospitals':'screen-hospital-search','btn-care-records':'screen-medical-records','btn-care-reminders':'screen-medicine-reminder','btn-sos-shortcut':'screen-emergency-sos','open-appointments':'screen-appointment-booking','result-find-hospital':'screen-hospital-search','bed-find-hospital':'screen-hospital-search','sos-home':'screen-dashboard'};
  for (const [id,target] of Object.entries(nav)) {
    $(id).addEventListener('click',()=>routeToScreen(target));
    if (!['BUTTON','A'].includes($(id).tagName)) {$(id).setAttribute('role','button');$(id).tabIndex=0;$(id).addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();routeToScreen(target);}});}
  }
  let slide = 0;
  const slides = all('.onboarding-slide'), dots=all('.onboarding-dots .dot');
  function selectSlide(i) {slide=i;slides.forEach((x,n)=>x.classList.toggle('active',i===n));dots.forEach((x,n)=>x.classList.toggle('active',i===n));}
  dots.forEach((x,i)=>x.addEventListener('click',()=>selectSlide(i)));
  on('onboarding-next-btn','click',()=>slide<slides.length-1?selectSlide(slide+1):routeToScreen('screen-login'));

  function bindForm(id,status,handler) {
    on(id,'submit', async e=>{
      e.preventDefault(); const form=$(id), controls=all('button',form), epoch=generation;
      controls.forEach(b=>b.disabled=true);setStatus(status,'Please wait…');
      try {await handler();} catch (e) {if(epoch===generation) setStatus(status,msg(e),true);}
      finally {controls.forEach(b=>b.disabled=false);}
    });
  }
  on('show-register','click',()=>{show('login-form',false);show('register-form');});
  on('back-login','click',()=>{show('register-form',false);show('login-form');});
  bindForm('login-form','login-status',async()=>{
    const data=await api('/auth/login',{method:'POST',auth:false,body:{email:value('login-email'),password:$('login-pass').value}});
    if(!data.success||!data.token) throw new Error(data.message||'Login failed.');
    generation++;token=data.token;sessionStorage.setItem('healthai.token',token);
    $('login-pass').value='';setStatus('login-status','');routeToScreen('screen-dashboard');
  });
  bindForm('register-form','register-status',async()=>{
    await api('/auth/register',{method:'POST',auth:false,body:{name:value('register-name'),email:value('register-email'),phone:value('register-phone'),password:$('register-password').value}});
    const email=value('register-email');$('register-form').reset();show('register-form',false);show('login-form');$('login-email').value=email;setStatus('login-status','Registration successful. Sign in with your password.');
  });
  on('profile-logout','click',()=>logoutLocal('Signed out.'));

  async function loadDashboard() {
    const epoch=generation;setStatus('dashboard-status','Loading your dashboard…');
    try {
      const d=await api('/dashboard');if(epoch!==generation)return;dashboard=d;
      set('dashboard-user-name',d.name);set('dashboard-user-initials',d.initials);
      set('dashboard-appointments-count',d.appointments);set('dashboard-records-count',d.medicalRecords);set('dashboard-reminders-count',d.medicineReminders);
      setSidebar(d.name,d.email,d.initials);
      fillList('dashboard-upcoming',d.upcomingAppointments||[],a=>card(a.doctorName||'Appointment',`${a.scheduledAt||''} · ${a.status||''}`),'No upcoming appointments.');
      fillList('dashboard-recent-records',d.recentMedicalRecords||[],r=>card(r.title,r.category||''),'No medical documents yet.');
      await loadNotifications();if(epoch===generation)setStatus('dashboard-status','');
    } catch(e){if(epoch===generation)setStatus('dashboard-status',msg(e),true);}
  }
  let desktopRemindersEnabled=false, notifiedMedicine=new Set(), notificationPollBusy=false, activeDesktopAlert=null;
  function resetDesktopReminders(){
    desktopRemindersEnabled=false;notifiedMedicine.clear();
    try{activeDesktopAlert?.close();}catch(e){}
    activeDesktopAlert=null;
    set('desktop-reminders-toggle','Enable desktop reminders');
    setStatus('desktop-reminder-status','Optional desktop alerts require permission and an open signed-in page.');
  }
  function renderNotifications(data){
    fillList('dashboard-notifications',data,n=>{
      const c=card(n.type,n.message);c.append(newNode('p',fmtDate(n.createdAt),'integration-note'));
      if(!n.readStatus)c.append(action('Mark read',async()=>{try{await api('/notifications/'+safeId(n.id)+'/read',{method:'PATCH'});await loadNotifications();}catch(e){setStatus('dashboard-status',msg(e),true);}}));
      else c.append(newNode('span','Read','integration-note'));
      return c;
    },'No in-app notifications.');
  }
  async function loadNotifications(){
    const epoch=generation;
    try{const data=await api('/notifications');if(epoch===generation&&currentScreen==='screen-dashboard')renderNotifications(data);return data;}
    catch(e){if(epoch===generation&&currentScreen==='screen-dashboard')fillList('dashboard-notifications',[],()=>null,msg(e));return null;}
  }
  function maybeDesktopRemind(data){
    if(!desktopRemindersEnabled||!('Notification' in window)||Notification.permission!=='granted')return;
    const recent=data.filter(n=>n.type==='MEDICINE'&&!n.readStatus&&!notifiedMedicine.has(n.id)
                && Number.isFinite(Date.parse(n.createdAt)) && Date.now()-Date.parse(n.createdAt)>=0
                && Date.now()-Date.parse(n.createdAt)<24*60*60*1000);
    if(!recent.length)return;
    try{
      activeDesktopAlert?.close();
      activeDesktopAlert=new Notification('HealthAI reminder',{body:'You have a scheduled reminder in your account. Review its status in HealthAI.',tag:'healthai-reminder'});
      recent.forEach(n=>notifiedMedicine.add(n.id));
      setStatus('desktop-reminder-status','Desktop alert requested. Review your in-app reminder status.');
    }catch(e){setStatus('desktop-reminder-status','Desktop alerts unavailable here; in-app reminders still work.',true);}
  }
  async function pollNotifications(){
    if(!token||notificationPollBusy)return;
    notificationPollBusy=true;const epoch=generation;
    try{
      const data=await api('/notifications');if(epoch!==generation)return;
      if(currentScreen==='screen-dashboard')renderNotifications(data);
      maybeDesktopRemind(data);
    }catch(e){/* authentication handling belongs to api(); do not silently mark alerts sent */}
    finally{notificationPollBusy=false;}
  }
  on('desktop-reminders-toggle','click',async()=>{
    if(desktopRemindersEnabled){resetDesktopReminders();return;}
    if(!('Notification' in window)||!window.isSecureContext){setStatus('desktop-reminder-status','Desktop notification API is unavailable. In-app reminders still work.',true);return;}
    const epoch=generation;
    try{
      const permission=await Notification.requestPermission();
      if(epoch!==generation)return;
      if(permission!=='granted'){setStatus('desktop-reminder-status','Notification permission not granted. In-app reminders still work.',true);return;}
      desktopRemindersEnabled=true;
      set('desktop-reminders-toggle','Disable desktop reminders');
      setStatus('desktop-reminder-status','Enabled for this signed-in page. Close the page or sign out to stop alerts.');
      await pollNotifications();
    }catch(e){if(epoch===generation)setStatus('desktop-reminder-status','Desktop alerts are unavailable.',true);}
  });
  setInterval(pollNotifications,60000);
  document.addEventListener('visibilitychange',()=>{if(!document.hidden)pollNotifications();});
  on('dashboard-refresh','click',loadDashboard);
  on('read-all-notifications','click',async()=>{try{await api('/notifications/read-all',{method:'PATCH'});await loadNotifications();}catch(e){setStatus('dashboard-status',msg(e),true);}});
  // Profile
  function renderProfile(p) {
    profile=p;
    const fields={'profile-name':'name','profile-age':'age','profile-email':'email','profile-phone':'phone','profile-blood-group':'bloodGroup','profile-allergies':'allergies','profile-conditions':'conditions','profile-emergency-name':'emergencyContactName','profile-emergency-phone':'emergencyContactPhone','profile-dob':'dateOfBirth'};
    for(const [id,key] of Object.entries(fields))set(id,p[key] == null || p[key] === '' ? 'Not provided' : p[key]);
  }
  async function loadProfile() {
    const epoch=generation;setStatus('profile-status','Loading profile…');
    try{const p=await api('/profile');if(epoch!==generation)return;renderProfile(p);setStatus('profile-status','');}catch(e){if(epoch===generation)setStatus('profile-status',msg(e),true);}
  }
  on('profile-edit','click',()=>{
    if(!profile){setStatus('profile-status','Profile not loaded. Please refresh.',true);return;}
    const fields={'edit-name':'name','edit-phone':'phone','edit-age':'age','edit-dob':'dateOfBirth','edit-blood':'bloodGroup','edit-allergies':'allergies','edit-conditions':'conditions','edit-emergency-name':'emergencyContactName','edit-emergency-phone':'emergencyContactPhone'};
    for(const [id,key] of Object.entries(fields))$(id).value=profile[key]??'';
    show('profile-form');$('profile-form').scrollIntoView({block:'start',behavior:'smooth'});
  });
  on('profile-cancel','click',()=>show('profile-form',false));
  bindForm('profile-form','profile-edit-status',async()=>{
    const payload={name:value('edit-name'),phone:value('edit-phone'),bloodGroup:value('edit-blood'),allergies:value('edit-allergies'),conditions:value('edit-conditions'),emergencyContactName:value('edit-emergency-name'),emergencyContactPhone:value('edit-emergency-phone')};
    if(value('edit-age')!=='')payload.age=Number(value('edit-age'));
    if(value('edit-dob'))payload.dateOfBirth=value('edit-dob');
    renderProfile(await api('/profile',{method:'PUT',body:payload}));show('profile-form',false);setStatus('profile-status','Profile saved.');
  });

  // Medical records: the server stores file bytes; never expose auth tokens in URLs.
  function openRecordForm(){show('record-form');$('record-form').scrollIntoView({block:'start',behavior:'smooth'});}
  on('btn-upload-record-mock','click',openRecordForm);on('record-add','click',openRecordForm);
  on('record-cancel','click',()=>show('record-form',false));on('record-refresh','click',loadRecords);
  bindForm('record-form','record-upload-status',async()=>{
    const file=$('record-file').files[0];
    if(!file||file.size===0||file.size>5*1024*1024)throw new Error('Select a non-empty PDF, PNG or JPEG no larger than 5 MB.');
    const payload=new FormData();payload.append('title',value('record-title'));payload.append('category',value('record-category'));payload.append('file',file);
    await api('/medical-records',{method:'POST',body:payload});$('record-form').reset();show('record-form',false);await loadRecords();setStatus('records-status','Document uploaded.');
  });
  let searchTimer;
  on('record-search','input',()=>{clearTimeout(searchTimer);searchTimer=setTimeout(loadRecords,250);});
  all('[data-category]').forEach(el=>{const filter=()=>{recordCategory=el.dataset.category;all('[data-category]').forEach(x=>x.classList.toggle('active',x===el));loadRecords();};el.addEventListener('click',filter);el.addEventListener('keydown',e=>{if(e.key==='Enter'||e.key===' '){e.preventDefault();filter();}});});
  async function loadRecords(){
    if(!token)return;const epoch=generation,request=++recordRequest;setStatus('records-status','Loading records…');
    const q=new URLSearchParams();if(value('record-search'))q.set('q',value('record-search'));if(recordCategory)q.set('category',recordCategory);
    try{
      const arr=await api('/medical-records?'+q);if(epoch!==generation||request!==recordRequest)return;
      show('records-empty-state',!arr.length&&!q.toString());
      fillList('record-list',arr,r=>{
        const c=card(r.title,`${r.category} · ${Math.ceil(r.size/1024)} KB · ${fmtDate(r.createdAt)}`);
        const buttons=newNode('div',null,'integration-actions');
        buttons.append(action('Download',async()=>{try{const b=await api('/medical-records/'+safeId(r.id)+'/download',{blob:true});const url=URL.createObjectURL(b);const a=newNode('a');a.href=url;a.download=r.fileName||'medical-record';a.click();setTimeout(()=>URL.revokeObjectURL(url),1500);}catch(e){setStatus('records-status',msg(e),true);}}),
        action('Edit title',async()=>{const title=prompt('New record title',r.title);if(title==null||!title.trim())return;try{await api('/medical-records/'+safeId(r.id),{method:'PUT',body:{title:title.trim(),category:r.category}});loadRecords();}catch(e){setStatus('records-status',msg(e),true);}}),
        action('Delete',async()=>{if(!confirm('Permanently delete this record?'))return;try{await api('/medical-records/'+safeId(r.id),{method:'DELETE'});loadRecords();}catch(e){setStatus('records-status',msg(e),true);}}));
        c.append(buttons);return c;
      },'No matching medical records.');setStatus('records-status','');
    }catch(e){if(epoch===generation&&request===recordRequest)setStatus('records-status',msg(e),true);}
  }
  // Medication schedule — uses user's prescribed dosage only.
  function openMedicine(m){
    medicineEditId=m?.id??null;$('medicine-form').reset();
    const values={'medicine-name':m?.name||'','medicine-dosage':m?.dosage||'','medicine-instructions':m?.instructions||'','medicine-start':m?.startDate||today(),'medicine-end':m?.endDate||today(),'medicine-time':m?.scheduledTime?.slice(0,5)||''};
    for(const [id,v] of Object.entries(values))$(id).value=v;
    $('medicine-active').checked=m?.active??true;show('medicine-form');$('medicine-form').scrollIntoView({block:'start',behavior:'smooth'});
  }
  on('medicine-add','click',()=>openMedicine());on('btn-add-dosage','click',()=>openMedicine());on('medicine-cancel','click',()=>show('medicine-form',false));on('medicine-refresh','click',loadMedicine);
  bindForm('medicine-form','medicine-form-status',async()=>{
    const startDate=value('medicine-start'),endDate=value('medicine-end');if(endDate<startDate)throw new Error('End date must not precede start date.');
    const payload={name:value('medicine-name'),dosage:value('medicine-dosage'),instructions:value('medicine-instructions'),startDate,endDate,scheduledTime:value('medicine-time')+':00',active:$('medicine-active').checked};
    await api('/medicine-reminders'+(medicineEditId!=null?'/'+safeId(medicineEditId):''),{method:medicineEditId!=null?'PUT':'POST',body:payload});show('medicine-form',false);medicineEditId=null;await loadMedicine();setStatus('medicine-status','Reminder saved.');
  });
  async function loadMedicine(){
    const epoch=generation;setStatus('medicine-status','Loading reminders…');
    try{const [arr,history]=await Promise.all([api('/medicine-reminders'),api('/medicine-reminders/history')]);if(epoch!==generation)return;
      fillList('medicine-list',arr,m=>{
        const c=card(m.name,`${m.dosage} · ${m.scheduledTime?.slice(0,5)||'—'} · ${m.startDate} to ${m.endDate} · ${m.active?'Active':'Paused'}`);
        if(m.instructions)c.append(newNode('p',m.instructions));const day=today(),log=history.find(l=>l.reminderId===m.id&&l.doseDate===day);
        if(log)c.append(newNode('p','Today: '+log.status));
        const actions=newNode('div',null,'integration-actions');
        if(m.active&&day>=m.startDate&&day<=m.endDate){
          if(log?.status!=='TAKEN')actions.append(action('Record taken today',async()=>{if(!confirm('Record that you already took the scheduled dose?'))return;try{await api('/medicine-reminders/'+safeId(m.id)+'/taken?date='+day,{method:'POST'});loadMedicine();}catch(e){setStatus('medicine-status',msg(e),true);}}));
          if(log?.status!=='MISSED'&&day+'T'+m.scheduledTime.slice(0,5)<=indiaLocalTime())actions.append(action('Record missed today',async()=>{if(!confirm('Record that the scheduled dose was missed? This is only a history entry.'))return;try{await api('/medicine-reminders/'+safeId(m.id)+'/missed?date='+day,{method:'POST'});loadMedicine();}catch(e){setStatus('medicine-status',msg(e),true);}}));
        }
        actions.append(action('Edit',()=>openMedicine(m)),action('Delete',async()=>{if(!confirm('Delete this reminder? Dose history remains.'))return;try{await api('/medicine-reminders/'+safeId(m.id),{method:'DELETE'});loadMedicine();}catch(e){setStatus('medicine-status',msg(e),true);}}));c.append(actions);return c;
      },'No reminders yet.');
      fillList('medicine-history',history,l=>card(l.status,`${l.doseDate} · Reminder #${l.reminderId}`),'No dose history.');setStatus('medicine-status','');
    }catch(e){if(epoch===generation)setStatus('medicine-status',msg(e),true);}
  }
  // Symptom guidance: AI is optional and requires consent for local processing.
  let wizardStep=1;const wizard=all('.symptom-wizard-step');
  function renderWizard(){
    wizard.forEach((el,i)=>el.classList.toggle('active',i===wizardStep-1));
    $('symptom-step-bar').style.width=(wizardStep*50)+'%';
    $('wizard-symptom-back').style.display=wizardStep===1?'none':'block';
    set('wizard-symptom-next',wizardStep===1?'Continue':'Get informational guidance');updateSeverityLabel();
  }
  all('.symptom-box-item').forEach(el=>el.addEventListener('click',()=>el.classList.toggle('selected')));
  function updateSeverityLabel(){
    const n=Number(value('wizard-severity-slider'));
    set('severity-gauge-value',(n<=4?'Mild':n<=7?'Moderate':'Severe')+' ('+n+'/10)');
  }
  on('wizard-severity-slider','input',updateSeverityLabel);
  on('wizard-symptom-back','click',()=>{wizardStep=1;renderWizard();});
  on('wizard-symptom-next','click',async()=>{
    const symptoms=[...all('.symptom-box-item.selected').map(el=>el.dataset.symptom),value('analysis-search-input')].filter(Boolean).join(', ');
    if(!symptoms){alert('Enter or select a symptom.');return;}
    if(wizardStep===1){wizardStep=2;renderWizard();return;}
    if(!value('symptom-duration')){setStatus('symptom-status','Enter the duration.',true);return;}
    const n=Number(value('wizard-severity-slider')), severity=n<=4?'MILD':n<=7?'MODERATE':'SEVERE';
    $('wizard-symptom-next').disabled=true;
    setStatus('symptom-status', $('symptom-consent').checked && severity !== 'SEVERE' ? 'Running local AI. The first response may take a minute or two…' : 'Saving informational guidance…');
    try{
      symptomResult=await api('/symptoms/check',{method:'POST',timeoutMs:135000,body:{symptoms,duration:value('symptom-duration'),severity,consentToExternalProcessing:$('symptom-consent').checked}});
      set('symptom-result-mode',symptomResult.mode.replaceAll('_',' '));set('symptom-guidance',symptomResult.guidance);setStatus('symptom-status','');routeToScreen('screen-symptom-results');
    }catch(e){setStatus('symptom-status',msg(e),true);}finally{$('wizard-symptom-next').disabled=false;}
  });
  async function loadSymptomHistory(){try{const arr=await api('/symptoms/history');fillList('symptom-history',arr,r=>card(r.symptoms,`${r.duration} · ${r.mode} · ${fmtDate(r.createdAt)}`),'No previous checks.');}catch(e){fillList('symptom-history',[],()=>null,msg(e));}}
  // Local OpenStreetMap snapshot; distance is approximate, not driving distance.
  function getLocation(){
    return new Promise((resolve,reject)=>{
      if(!navigator.geolocation){reject(new Error('Location access is unavailable.'));return;}
      navigator.geolocation.getCurrentPosition(p=>resolve({latitude:p.coords.latitude,longitude:p.coords.longitude}),()=>reject(new Error('Location permission denied or unavailable.')),{timeout:10000,maximumAge:0});
    });
  }
  on('hospital-location','click',async()=>{
    const epoch=generation;
    try {
      const position=await getLocation();
      if(epoch!==generation)return;
      $('hospital-lat').value=position.latitude.toFixed(2);
      $('hospital-lng').value=position.longitude.toFixed(2);
      setStatus('hospital-status','Approximate coordinates ready. Select Search nearby facilities.');
    } catch(e) {if(epoch===generation)setStatus('hospital-status',msg(e)+' You can enter coordinates manually.',true);}
  });
  function safeMapUrl(raw){
    try{const u=new URL(raw);return u.protocol==='https:'&&u.hostname==='www.openstreetmap.org'&&/^\/(node|way|relation)\/\d+$/.test(u.pathname)?u.href:null;}catch{return null;}
  }
  bindForm('hospital-form','hospital-status',async()=>{
    const a=value('hospital-lat'), b=value('hospital-lng'), lat=Number(a), lng=Number(b);
    if(!a||!b||!Number.isFinite(lat)||!Number.isFinite(lng)||Math.abs(lat)>90||Math.abs(lng)>180)throw new Error('Enter valid latitude and longitude or use your location.');
    const params=new URLSearchParams({q:value('hosp-search-field'),lat:lat.toFixed(2),lng:lng.toFixed(2)});
    $('hospital-results').replaceChildren();
    const result=await api('/hospitals/search?'+params,{timeoutMs:40000});
    const places=result?.places||[];
    fillList('hospital-results',places,h=>{
      const distance=Number.isFinite(h.distanceKm)?' · about '+h.distanceKm+' km straight-line':'';
      const c=card(h.displayName?.text||'Healthcare facility',(h.facilityType||'Facility')+distance+' · '+(h.formattedAddress||'Address unavailable'));
      c.append(action('View details',()=>{
        hospital=h;set('hospital-detail-name',h.displayName?.text||'Healthcare facility');
        set('hospital-detail-address',(h.formattedAddress||'Address unavailable')+distance);
        set('hospital-detail-phone',h.nationalPhoneNumber||'Phone unavailable');
        const url=safeMapUrl(h.mapUrl);show('hospital-detail-map',!!url);
        if(url)$('hospital-detail-map').href=url;else $('hospital-detail-map').removeAttribute('href');
        const phone=String(h.nationalPhoneNumber||'').trim();
        $('hospital-detail-contact').disabled=!/^\+?[\d ()-]{5,25}$/.test(phone);
        routeToScreen('screen-hospital-detail');
      }));return c;
    },'No mapped facilities match this area/name in the local extract. Try coordinates inside the imported area.');
    setStatus('hospital-status',places.length+' mapped facilities shown from offline data'+(result?.limited?' (limited result set).':'.')+(result?.importedAtUtc?' Imported '+fmtDate(result.importedAtUtc)+'.':''));
  });
  on('hospital-detail-contact','click',()=>{
    const raw=String(hospital?.nationalPhoneNumber||'').trim();
    if(/^\+?[\d ()-]{5,25}$/.test(raw))location.href='tel:'+raw.replace(/[^+\d]/g,'');
  });
  // Local provider accounts; test accounts are explicitly labelled.
  on('doctor-search','click',loadDoctors);
  async function loadDoctors(){
    setStatus('doctor-status','Loading directory…');
    try{
      const docs=await api('/doctors?q='+encodeURIComponent(value('doctor-query')));
      fillList('doctor-list',docs,d=>{
        const c=card(d.name,d.specialization+' · '+d.hospital+(d.demo?' · TEST ACCOUNT':''));
        c.append(action('Request appointment',()=>{selectedDoctor=d.id;appointmentEditId=null;routeToScreen('screen-appointment-booking');}));
        return c;
      },'No active providers match. The local owner can provision a test provider.');
      setStatus('doctor-status','Local HealthAI directory.');
    }catch(e){setStatus('doctor-status',msg(e),true);}
  }
  const statusLabel = status => ({
    PENDING:'Pending provider confirmation',CONFIRMED:'Confirmed in HealthAI',DECLINED:'Declined by provider',
    CANCELLED:'Cancelled',DEMO_BOOKED:'Legacy sample booking'
  })[status] || status;
  async function loadAppointments(){
    setStatus('appointment-status','Loading…');
    try{
      const [docs,arr]=await Promise.all([api('/doctors'),api('/appointments')]);
      const select=$('appointment-doctor'), before=select.value;
      select.replaceChildren(...docs.map(d=>{const o=newNode('option',d.name+(d.demo?' — TEST ACCOUNT':''));o.value=d.id;return o;}));
      if(selectedDoctor!=null)select.value=String(selectedDoctor);else if(before)select.value=before;
      if(select.selectedIndex<0 && docs.length)select.selectedIndex=0;
      fillList('appointment-list',arr,a=>{
        const c=card(a.doctorName||'Appointment',a.scheduledAt+' · '+statusLabel(a.status)+(a.testProvider?' · TEST ACCOUNT':''));
        const active=a.providerBooking===true && ['PENDING','CONFIRMED'].includes(a.status);
        if(active && a.scheduledAt>indiaLocalTime()){
          c.append(action('Reschedule',()=>{
            appointmentEditId=a.id;select.value=String(a.doctorId);
            $('appointment-time').value=a.scheduledAt.slice(0,16);$('appointment-reason').value=a.reason||'';
            setStatus('appointment-status','Editing appointment: provider confirmation will be required again.');
            $('appointment-form').scrollIntoView({block:'start'});
          }));
        }
        if(active||a.status==='DEMO_BOOKED'){
          c.append(action('Cancel',async()=>{
            if(!confirm('Cancel this appointment in HealthAI?'))return;
            try{await api('/appointments/'+safeId(a.id)+'/cancel',{method:'PATCH'});await loadAppointments();}
            catch(e){setStatus('appointment-status',msg(e),true);}
          }));
        }
        return c;
      },'No appointments.');
      setStatus('appointment-status',docs.length?'':'No active providers. Follow the local test-provider setup guide.');
      // Align HTML datetime-local step base to the next 30-minute India-time slot.
      const wallTime = Date.parse(indiaLocalTime()+':00Z');
      $('appointment-time').min = new Date((Math.floor(wallTime / 1800000) + 1) * 1800000).toISOString().slice(0,16);
    }catch(e){setStatus('appointment-status',msg(e),true);}
    if(token) await loadProviderBookings();
  }
  bindForm('appointment-form','appointment-status',async()=>{
    const time=value('appointment-time');
    if(!time||time<=indiaLocalTime())throw new Error('Choose a future date/time in India time.');
    const doctorId=Number(value('appointment-doctor'));
    if(!Number.isSafeInteger(doctorId)||doctorId<=0)throw new Error('Select an active provider.');
    const payload={doctorId,scheduledAt:time.length===16?time+':00':time,reason:value('appointment-reason')};
    await api('/appointments'+(appointmentEditId!=null?'/'+safeId(appointmentEditId):''),{method:appointmentEditId!=null?'PUT':'POST',body:payload});
    appointmentEditId=null;selectedDoctor=null;$('appointment-form').reset();
    await loadAppointments();
    setStatus('appointment-status','Request saved. Awaiting provider confirmation.');
  });
  on('provider-refresh','click',loadProviderBookings);
  async function loadProviderBookings(){
    const epoch=generation;
    show('provider-panel',false);
    $('provider-list').replaceChildren();
    try{
      const me=await api('/provider/me');
      if(epoch!==generation||!me.enabled)return;
      show('provider-panel');
      set('provider-name',me.doctor.name+(me.doctor.demo?' · TEST ACCOUNT':''));
      setStatus('provider-status','Loading…');
      const requests=await api('/provider/appointments');
      if(epoch!==generation)return;
      fillList('provider-list',requests,a=>{
        const c=card(a.patientName,a.scheduledAt+' · '+statusLabel(a.status));
        if(a.reason)c.append(newNode('p','Reason: '+a.reason));
        if(a.status==='PENDING'){
          for(const [label,decision] of [['Confirm','confirm'],['Decline','decline']]){
            c.append(action(label,async()=>{
              if(!confirm(label+' this HealthAI request?'))return;
              try{await api('/provider/appointments/'+safeId(a.id)+'/'+decision,{method:'PATCH'});await loadProviderBookings();}
              catch(e){if(epoch===generation)setStatus('provider-status',msg(e),true);}
            },decision==='confirm'));
          }
        }
        return c;
      },'No requests assigned to this account.');
      setStatus('provider-status','');
    }catch(e){if(epoch===generation && !$('provider-panel').hidden)setStatus('provider-status',msg(e),true);}
  }
  // SOS handoff is user-initiated; no automated SMS, call or dispatch.
  // Draft coordinates never enter the backend event log or browser storage.
  let sosDraftVersion=0;
  function resetSosDraft(){
    sosDraftVersion++;
    $('sos-draft').value='';
    $('sos-share').disabled=true;$('sos-copy').disabled=true;
    $('sos-prepare').disabled=false;$('record-sos-location').disabled=false;
    setStatus('sos-share-status','');
  }
  function validContact(raw){
    const value=String(raw||'').trim();
    if(!/^\+?[\d ()-]{5,25}$/.test(value))return '';
    const number=value.replace(/[^+\d]/g,'');
    return /^\+?\d{5,18}$/.test(number)?number:'';
  }
  async function loadEmergency(){
    const epoch=generation;
    resetSosDraft();$('sos-purpose').value='DRILL';
    show('sos-contact-call',false);$('sos-contact-call').removeAttribute('href');
    set('sos-contact','Loading saved contact…');setStatus('sos-status','');
    try{
      const data=await api('/emergency/contact');
      if(epoch!==generation||currentScreen!=='screen-emergency-sos')return;
      set('sos-contact',data.name?data.name+' · '+(data.phone||'No phone'):'No emergency contact saved.');
      const number=validContact(data.phone);
      if(number){$('sos-contact-call').href='tel:'+number;show('sos-contact-call');}
    }catch(e){
      if(epoch===generation&&currentScreen==='screen-emergency-sos')set('sos-contact',msg(e));
    }
    if(epoch===generation&&currentScreen==='screen-emergency-sos')await loadSosHistory();
  }
  on('sos-edit-contact','click',()=>routeToScreen('screen-user-profile'));
  on('sos-purpose','change',resetSosDraft);
  on('sos-clear','click',resetSosDraft);

  async function prepareSosMessage(withLocation){
    resetSosDraft();
    const epoch=generation, version=sosDraftVersion;
    const mode=value('sos-purpose');
    // Practice drafts are always clearly labelled. Live assistance is never sent automatically.
    let draft=mode==='DRILL'
      ? 'HealthAI practice message — TEST ONLY. No emergency. Please ignore.'
      : 'I need assistance. Please contact me as soon as you can.';
    try{
      if(withLocation){
        if(!confirm('Include your device-reported location in this draft? It will be visible to anyone you share it with. It is not stored by HealthAI.'))return;
        $('sos-prepare').disabled=true;$('record-sos-location').disabled=true;
        setStatus('sos-share-status','Waiting for optional location permission. Clear the draft to cancel and prepare text without location.');
        try{
          const p=await getLocation();
          if(epoch!==generation||version!==sosDraftVersion||currentScreen!=='screen-emergency-sos')return;
          const lat=p.latitude.toFixed(5),lng=p.longitude.toFixed(5);
          draft+='\nDevice-reported location (may be inaccurate): '+lat+', '+lng
            +'\nhttps://www.openstreetmap.org/?mlat='+lat+'&mlon='+lng+'#map=16/'+lat+'/'+lng;
        }catch(e){
          if(epoch!==generation||version!==sosDraftVersion||currentScreen!=='screen-emergency-sos')return;
          $('sos-draft').value=draft;$('sos-share').disabled=false;$('sos-copy').disabled=false;
          setStatus('sos-share-status','Location unavailable. Text-only draft prepared; no message sent.',true);
          return;
        }
      }
      if(epoch!==generation||version!==sosDraftVersion||currentScreen!=='screen-emergency-sos')return;
      $('sos-draft').value=draft;$('sos-share').disabled=false;$('sos-copy').disabled=false;
      setStatus('sos-share-status','Draft ready. Nothing has been sent.');
    }finally{
      if(epoch===generation&&version===sosDraftVersion){
        $('sos-prepare').disabled=false;$('record-sos-location').disabled=false;
      }
    }
  }
  on('sos-prepare','click',()=>prepareSosMessage(false));
  on('record-sos-location','click',()=>prepareSosMessage(true));
  on('sos-copy','click',async()=>{
    const draft=$('sos-draft').value, epoch=generation, version=sosDraftVersion;if(!draft)return;
    try{
      if(!navigator.clipboard?.writeText)throw new Error('Clipboard unsupported');
      await navigator.clipboard.writeText(draft);
      if(epoch===generation&&version===sosDraftVersion)setStatus('sos-share-status','Copied. Choose your recipient and send manually. No delivery confirmed.');
    }catch(e){
      if(epoch!==generation||version!==sosDraftVersion)return;
      $('sos-draft').focus();$('sos-draft').select();
      setStatus('sos-share-status','Copy is unavailable. Select and copy the text manually.',true);
    }
  });
  on('sos-share','click',async()=>{
    const draft=$('sos-draft').value, epoch=generation, version=sosDraftVersion;if(!draft)return;
    if(!navigator.share){setStatus('sos-share-status','Device sharing is unavailable here. Use Copy message and your messaging app.');return;}
    try {
      await navigator.share({text:draft});
      if(epoch===generation&&version===sosDraftVersion)setStatus('sos-share-status','Share handoff completed. HealthAI cannot verify sending or receipt.');
    }catch(e){
      if(epoch===generation&&version===sosDraftVersion)setStatus('sos-share-status',e.name==='AbortError'?'Share cancelled; no delivery confirmed.':'Share unavailable. Use Copy message.',e.name!=='AbortError');
    }
  });

  async function loadSosHistory(){
    const epoch=generation;
    try{
      const events=await api('/emergency/history');
      if(epoch!==generation||currentScreen!=='screen-emergency-sos')return;
      fillList('sos-history',events,event=>{
        const kind=event.purpose==='DRILL'?'Practice event':event.purpose==='PERSONAL_LOG'?'Personal log':'Legacy record';
        const c=card(kind,fmtDate(event.createdAt)+' · Record only — no message sent');
        if(event.latitude!=null)c.append(newNode('p','Older record contains location data.'));
        c.append(action('Delete',async()=>{
          if(!confirm('Delete this private history record?'))return;
          try{await api('/emergency/history/'+safeId(event.id),{method:'DELETE'});await loadSosHistory();}
          catch(e){if(epoch===generation)setStatus('sos-status',msg(e),true);}
        }));
        return c;
      },'No saved events.');
    }catch(e){if(epoch===generation&&currentScreen==='screen-emergency-sos')setStatus('sos-status',msg(e),true);}
  }
  on('record-sos','click',async()=>{
    if(!confirm('Save a private record only? No coordinates, SMS, call or dispatch will be sent.'))return;
    const epoch=generation;
    $('record-sos').disabled=true;setStatus('sos-status','Saving history record…');
    try{
      const result=await api('/emergency/sos',{method:'POST',body:{purpose:value('sos-purpose')}});
      if(epoch!==generation||currentScreen!=='screen-emergency-sos')return;
      setStatus('sos-status',result.status==='RECORDED_NOT_SENT'?'Record saved. No call, message or dispatch made.':'Record response received. No delivery confirmed.');
      await loadSosHistory();
    }catch(e){if(epoch===generation)setStatus('sos-status',msg(e),true);}
    finally{$('record-sos').disabled=false;}
  });

  // Phase 8: actual compatible Bluetooth Heart Rate Service, or manual entry.
  let bleDevice=null, bleCharacteristic=null, bleLatest=null, bleVersion=0, bleListener=null, bleDisconnectListener=null;
  let analyticsData=null, analyticsVersion=0;
  function decodeHeartRate(view){
    if(!view||view.byteLength<2)return null;
    const flags=view.getUint8(0);
    // Sensor contact supported but absent: do not claim a measurement.
    if((flags&0x04)!==0&&(flags&0x02)===0)return null;
    const wide=(flags&1)!==0;
    if(wide&&view.byteLength<3)return null;
    const value=wide?view.getUint16(1,true):view.getUint8(1);
    return value>0?value:null;
  }
  function stopBluetooth(){
    bleVersion++;
    if(bleCharacteristic&&bleListener)bleCharacteristic.removeEventListener('characteristicvaluechanged',bleListener);
    if(bleDevice&&bleDisconnectListener)bleDevice.removeEventListener('gattserverdisconnected',bleDisconnectListener);
    try{if(bleDevice?.gatt?.connected)bleDevice.gatt.disconnect();}catch(e){}
    bleDevice=bleCharacteristic=bleLatest=bleListener=bleDisconnectListener=null;
    set('ble-value','—');set('ble-device-name','No device connected');
    $('ble-connect').disabled=false;$('ble-disconnect').disabled=true;$('ble-save').disabled=true;
    setStatus('ble-status','');
  }
  on('ble-connect','click',async()=>{
    stopBluetooth();
    if(!navigator.bluetooth||!window.isSecureContext){setStatus('ble-status','Web Bluetooth is unavailable on this browser/origin. Use manual entry.',true);return;}
    const epoch=generation,version=bleVersion;
    $('ble-connect').disabled=true;$('ble-disconnect').disabled=false;
    setStatus('ble-status','Choose a compatible heart-rate device.');
    let chosen=null;
    try{
      chosen=await navigator.bluetooth.requestDevice({filters:[{services:['heart_rate']}]});
      if(epoch!==generation||version!==bleVersion)return;
      bleDevice=chosen;
      bleDisconnectListener=()=>{
        if(version===bleVersion){stopBluetooth();setStatus('ble-status','Sensor disconnected. Reconnect to receive a new reading.');}
      };
      chosen.addEventListener('gattserverdisconnected',bleDisconnectListener);
      const gatt=await chosen.gatt.connect();
      if(epoch!==generation||version!==bleVersion){if(chosen.gatt.connected)chosen.gatt.disconnect();return;}
      const service=await gatt.getPrimaryService('heart_rate');
      const characteristic=await service.getCharacteristic('heart_rate_measurement');
      if(epoch!==generation||version!==bleVersion){if(chosen.gatt.connected)chosen.gatt.disconnect();return;}
      bleCharacteristic=characteristic;
      bleListener=event=>{
        if(epoch!==generation||version!==bleVersion)return;
        const rate=decodeHeartRate(event.target.value);
        if(rate===null){bleLatest=null;set('ble-value','—');$('ble-save').disabled=true;setStatus('ble-status','No usable sensor reading.');return;}
        bleLatest={rate,receivedAt:Date.now(),deviceName:(chosen.name||'Unnamed BLE sensor').slice(0,100)};
        set('ble-value',rate);$('ble-save').disabled=false;setStatus('ble-status','Browser-reported sensor reading. Save manually if desired.');
      };
      characteristic.addEventListener('characteristicvaluechanged',bleListener);
      await characteristic.startNotifications();
      if(epoch!==generation||version!==bleVersion){if(chosen.gatt.connected)chosen.gatt.disconnect();return;}
      set('ble-device-name',chosen.name||'Unnamed BLE heart-rate sensor');
      if(!bleLatest)setStatus('ble-status','Connected to the Heart Rate service; waiting for a measurement.');
    }catch(e){
      if(epoch!==generation||version!==bleVersion){try{if(chosen?.gatt?.connected)chosen.gatt.disconnect();}catch(err){}return;}
      stopBluetooth();setStatus('ble-status','Could not connect to a supported sensor. No reading was invented. Try manual entry.',true);
    }
  });
  on('ble-disconnect','click',()=>{stopBluetooth();setStatus('ble-status','Disconnected.');});
  on('ble-save','click',async()=>{
    const reading=bleLatest,epoch=generation,version=bleVersion;
    if(!reading||!bleDevice?.gatt?.connected||Date.now()-reading.receivedAt>30000){$('ble-save').disabled=true;setStatus('ble-status','Wait for a fresh reading before saving.',true);return;}
    if(!confirm('Save this browser-reported reading to your private measurement history?'))return;
    $('ble-save').disabled=true;
    try{
      await api('/wearables/metrics',{method:'POST',body:{metricType:'HEART_RATE',metricValue:reading.rate,
        measuredAt:new Date(reading.receivedAt).toISOString(),source:'BROWSER_BLE',deviceName:reading.deviceName}});
      if(epoch!==generation||version!==bleVersion)return;
      setStatus('ble-status','Reading recorded in history.');await loadMeasurements();
    }catch(e){if(epoch===generation&&version===bleVersion)setStatus('ble-status',msg(e),true);}
  });
  all('.connect-device-trigger-btn').forEach(b=>b.addEventListener('click',()=>{show('measurements-panel');$('measurements-panel').scrollIntoView({block:'start',behavior:'smooth'});loadMeasurements();}));
  on('measurements-close','click',()=>{stopBluetooth();show('measurements-panel',false);});
  bindForm('device-form','device-status',async()=>{
    await api('/wearables',{method:'POST',body:{name:value('device-name'),provider:value('device-provider')}});
    $('device-form').reset();await loadMeasurements();setStatus('device-status','Metadata registered. Hardware is not connected.');
  });
  bindForm('metric-form','metric-status',async()=>{
    const measuredAt=new Date(value('metric-time'));if(Number.isNaN(measuredAt.getTime())||measuredAt>Date.now())throw new Error('Choose an actual past or current measurement time.');
    const metricValue=Number(value('metric-value'));if(!Number.isFinite(metricValue)||metricValue<0)throw new Error('Enter a valid measurement.');
    await api('/wearables/metrics',{method:'POST',body:{metricType:value('metric-type'),metricValue,measuredAt:measuredAt.toISOString(),source:'MANUAL'}});
    $('metric-form').reset();await loadMeasurements();setStatus('metric-status','Manual measurement saved.');
  });
  function statCard(label,count){
    const box=newNode('div',null,'analytics-stat');
    box.append(newNode('strong',String(count)),newNode('span',label));return box;
  }
  function drawMetricChart(){
    const canvas=$('analytics-canvas'),ctx=canvas.getContext('2d');if(!ctx)return;
    const width=canvas.clientWidth||600,height=210,ratio=Math.max(1,Math.min(2,window.devicePixelRatio||1));
    canvas.width=Math.round(width*ratio);canvas.height=Math.round(height*ratio);ctx.scale(ratio,ratio);
    const type=value('analytics-metric');
    const data=(analyticsData?.measurements||[]).filter(m=>m.metricType===type&&Number.isFinite(m.metricValue)&&Number.isFinite(Date.parse(m.measuredAt))).sort((a,b)=>Date.parse(a.measuredAt)-Date.parse(b.measuredAt));
    if(!data.length){ctx.fillStyle='#64748b';ctx.font='13px sans-serif';ctx.fillText('No saved measurements in this range',12,30);set('analytics-metric-summary','No saved measurements for this metric.');canvas.setAttribute('aria-label','No saved measurements for '+type);return;}
    const values=data.map(m=>m.metricValue);
    let lo=Infinity,hi=-Infinity,total=0;for(const v of values){lo=Math.min(lo,v);hi=Math.max(hi,v);total+=v;}
    const unit=data[0].unit||'',summary=data.length+' saved reading(s) · min '+lo+' · max '+hi+' · mean '+(total/data.length).toFixed(1)+' '+unit;
    set('analytics-metric-summary',summary);canvas.setAttribute('aria-label',summary);
    const padding=hi===lo?Math.max(1,Math.abs(lo)*0.1):Math.max((hi-lo)*0.08,0.001);
    const ymin=Math.max(0,lo-padding),ymax=hi+padding;
    const left=44,right=Math.max(left+12,width-12),top=15,bottom=height-34;
    const start=analyticsData.fromMs,end=analyticsData.toMs;
    const x=t=>left+(right-left)*Math.max(0,Math.min(1,(t-start)/(end-start||1)));
    const y=v=>bottom-(bottom-top)*(v-ymin)/(ymax-ymin||1);
    ctx.strokeStyle='#cbd5e1';ctx.fillStyle='#64748b';ctx.font='11px sans-serif';
    for(let i=0;i<=4;i++){const v=ymin+(ymax-ymin)*i/4,p=y(v);ctx.beginPath();ctx.moveTo(left,p);ctx.lineTo(right,p);ctx.stroke();ctx.fillText(Number(v.toFixed(2)).toString(),2,p+4);}
    const shown=data.length>400?data.filter((_,i)=>i%Math.ceil(data.length/400)===0||i===data.length-1):data;
    ctx.fillStyle='#187c88';
    for(const m of shown){ctx.beginPath();ctx.arc(x(Date.parse(m.measuredAt)),y(m.metricValue),3,0,Math.PI*2);ctx.fill();}
    ctx.fillStyle='#64748b';ctx.fillText(new Date(start).toLocaleDateString(),left,height-10);ctx.textAlign='right';ctx.fillText(new Date(end).toLocaleDateString(),right,height-10);ctx.textAlign='left';
  }
  on('analytics-range','change',loadMeasurements);
  on('analytics-metric','change',drawMetricChart);
  window.addEventListener('resize',()=>{if(!$('measurements-panel').hidden&&currentScreen==='screen-dashboard'&&analyticsData)drawMetricChart();});
  async function loadMeasurements(){
    const epoch=generation,version=++analyticsVersion,now=new Date(),days=Number(value('analytics-range'))||30,from=new Date(now.getTime()-days*86400000);
    const params=new URLSearchParams({from:from.toISOString(),to:now.toISOString()});
    try{
      const [devices,analytics]=await Promise.all([api('/wearables'),api('/analytics?'+params)]);
      if(epoch!==generation||version!==analyticsVersion)return;
      analyticsData={...analytics,fromMs:from.getTime(),toMs:now.getTime()};
      fillList('device-list',devices,d=>{const c=card(d.name,d.provider+' · '+d.status);c.append(action('Remove',async()=>{if(!confirm('Remove device metadata?'))return;try{await api('/wearables/'+safeId(d.id),{method:'DELETE'});loadMeasurements();}catch(e){setStatus('device-status',msg(e),true);}}));return c;},'No registered devices.');
      const rows=(analytics.measurements||[]).slice().reverse();
      fillList('metric-list',rows.slice(0,100),m=>{
        const provenance=m.source==='BROWSER_BLE_REPORTED'?'Browser BLE (not attested)':'Manual';
        const c=card(m.metricType,m.metricValue+' '+m.unit+' · '+provenance+' · '+fmtDate(m.measuredAt));
        if(m.deviceName)c.append(newNode('p',m.deviceName));
        c.append(action('Delete',async()=>{if(!confirm('Delete this recorded measurement?'))return;try{await api('/wearables/metrics/'+safeId(m.id),{method:'DELETE'});loadMeasurements();}catch(e){setStatus('metric-status',msg(e),true);}}));
        return c;
      },'No saved measurements.');
      if(rows.length>100)$('metric-list').prepend(newNode('p','Showing the most recent 100 of '+rows.length+' measurements.','integration-note'));
      set('analytics-summary',analytics.adherencePercent==null?'No resolved dose records in this range.':analytics.adherencePercent.toFixed(1)+'% of resolved records marked taken. Unreported entries are excluded.');
      $('analytics-doses').replaceChildren(statCard('Taken',analytics.taken||0),statCard('Missed',analytics.missed||0),statCard('Unreported / due',analytics.unreported||0));
      const counts=analytics.appointmentStatusCounts||{};
      $('analytics-appointments').replaceChildren(...[['Pending','PENDING'],['Confirmed','CONFIRMED'],['Declined','DECLINED'],['Cancelled','CANCELLED'],['Legacy sample','DEMO_BOOKED']].map(([name,key])=>statCard(name,counts[key]||0)));
      drawMetricChart();
    }catch(e){if(epoch===generation&&version===analyticsVersion)setStatus('metric-status',msg(e),true);}
  }
  // Add the local provider directory shortcut without altering primary navigation.
  const appointmentSection=$('open-appointments').parentElement;
  appointmentSection.append(action('Doctor directory',()=>routeToScreen('screen-doctor-profile')));
  renderWizard();
  if(token){routeToScreen('screen-dashboard');}
  else {clearPrivateData();routeToScreen('screen-splash');setTimeout(()=>{if(currentScreen==='screen-splash')routeToScreen('screen-onboarding');},1200);}
});
