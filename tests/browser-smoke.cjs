/* Browser integration smoke test with local fixture responses, not a live healthcare backend.
   Requires Playwright + Chromium; run with node browser-smoke.cjs. */
const { chromium } = require('playwright');
const http = require('node:http');
const fs = require('node:fs');
const path = require('node:path');
const assert = require('node:assert/strict');
const server=http.createServer((req,res)=>{
 const file=path.join(__dirname,'../healthai-frontend',req.url==='/'?'index.html':req.url);
 if(!['index.html','app.js','style.css','sos.css','final.css'].includes(path.basename(file))){res.writeHead(404);return res.end();}
 const ext=path.extname(file);res.setHeader('Content-Type',ext==='.html'?'text/html':ext==='.js'?'application/javascript':'text/css');
 res.end(fs.readFileSync(file));
});
(async()=>{
 await new Promise(r=>server.listen(0,'127.0.0.1',r));
 const browser=await chromium.launch({headless:true,...(process.env.CHROMIUM_PATH?{executablePath:process.env.CHROMIUM_PATH}:{}),args:['--no-sandbox']});
 try{
 const page=await browser.newPage({viewport:{width:1280,height:800}});const errors=[];page.on('pageerror',e=>errors.push(e.message));
 const user={name:'Integration Test',email:'test@example.com',phone:'1234567890',age:25,bloodGroup:'O+',allergies:'None',conditions:'None'};
 const events=[],appointments=[],metrics=[],records=[], medicines=[],history=[],notifications=[{id:1,type:'MEDICINE',message:'Test reminder',readStatus:false}];let expired=false;
 await page.route('https://fonts.googleapis.com/**',r=>r.abort());await page.route('https://fonts.gstatic.com/**',r=>r.abort());
 await page.route('**/api/**',async route=>{
  const req=route.request(), url=new URL(req.url()), p=url.pathname.slice(4), method=req.method();
  const ok=(json,status=200)=>route.fulfill({status,json,headers:{'Access-Control-Allow-Origin':'*','Access-Control-Allow-Headers':'authorization,content-type','Access-Control-Allow-Methods':'GET,POST,PUT,DELETE,PATCH,OPTIONS'}});
  if(method==='OPTIONS')return ok({},200);
  if(p==='/auth/login')return ok({success:true,token:'fixture-token'});
  if(p==='/auth/register')return ok({success:true},201);
  if(expired||req.headers().authorization!=='Bearer fixture-token')return ok({message:'Authentication required'},401);
  if(p==='/dashboard')return ok({name:user.name,email:user.email,initials:'IT',appointments:0,medicalRecords:records.length,medicineReminders:medicines.length,upcomingAppointments:[],recentMedicalRecords:records,notifications});
  if(p==='/profile'){if(method==='PUT')Object.assign(user,req.postDataJSON());return ok(user);}
  if(p==='/notifications')return ok(notifications);
  if(p==='/notifications/read-all'||p.endsWith('/read')){notifications.forEach(n=>n.readStatus=true);return ok({success:true});}
  if(p==='/medical-records'){
   if(method==='POST'){records.push({id:1,title:'Test document',category:'LAB',size:100,fileName:'record.pdf',createdAt:new Date().toISOString()});return ok(records[0],201);}return ok(records);
  }
  if(p==='/medical-records/1/download')return route.fulfill({status:200,body:'%PDF-test',contentType:'application/pdf',headers:{'Access-Control-Allow-Origin':'*'}});
  if(p==='/medicine-reminders'){if(method==='POST'){medicines.push({id:1,...req.postDataJSON()});return ok(medicines[0],201);}return ok(medicines);}
  if(p==='/medicine-reminders/history')return ok(history);
  if(p==='/medicine-reminders/1/taken'){history.push({id:1,reminderId:1,doseDate:url.searchParams.get('date'),status:'TAKEN'});return ok(history[0]);}
  if(p==='/symptoms/check'){const body=req.postDataJSON();assert.equal(body.severity,'MILD');assert.equal(body.consentToExternalProcessing,true);return ok({mode:'AI_ASSISTED',guidance:'Fixture: informational guidance only.'});}
  if(p==='/symptoms/history')return ok([]);
  if(p==='/hospitals/search')return ok({dataMode:'OFFLINE_SNAPSHOT',places:[],importedAtUtc:new Date().toISOString()});
  if(p==='/doctors')return ok([{id:1,name:'Sample Doctor A',specialization:'General Medicine',hospital:'Demo Clinic',demo:true}]);
  if(p==='/appointments'){if(method==='POST'){appointments.push({id:1,doctorName:'Test Provider',providerBooking:true,testProvider:true,status:'PENDING',...req.postDataJSON()});return ok(appointments[0],201);}return ok(appointments);}
  if(p==='/provider/me')return ok({enabled:false});
  if(p==='/emergency/contact')return ok({name:'',phone:'',delivery:'NOT_CONFIGURED'});
  if(p==='/emergency/history')return ok(events);
  if(p==='/emergency/sos'){const b=req.postDataJSON();assert.equal(b.purpose,'DRILL');assert.equal(b.latitude,undefined);events.push({id:1,purpose:'DRILL',status:'RECORDED_NOT_SENT',createdAt:new Date().toISOString()});return ok(events[0]);}
  if(p==='/emergency/history/1'&&method==='DELETE'){events.splice(0);return route.fulfill({status:204});}
  if(p==='/wearables')return ok([]);
  if(p==='/wearables/metrics'&&method==='POST'){metrics.push({id:metrics.length+1,unit:'bpm',source:'MANUAL',...req.postDataJSON()});return ok(metrics.at(-1));}
  if(p==='/analytics')return ok({measurements:metrics,adherencePercent:null,taken:0,missed:0,unreported:0,appointmentStatusCounts:{}});
  throw new Error('Unexpected request '+method+' '+p);
 });
 const waitText=(selector,text)=>page.locator(selector).filter({hasText:text}).waitFor();
 await page.goto('http://127.0.0.1:'+server.address().port);
 await page.locator('#screen-onboarding.active').waitFor();
 await page.click('#onboarding-next-btn');await page.click('#onboarding-next-btn');
 await page.fill('#login-email','test@example.com');await page.fill('#login-pass','ExamplePass123!');await page.click('#login-submit-btn');
 await waitText('#dashboard-user-name','Integration Test');
 await page.click('#dash-to-profile');await waitText('#profile-name','Integration Test');
 await page.click('#profile-edit');await page.fill('#edit-name','Updated Test');await page.locator('#profile-form button[type=submit]').click();await waitText('#profile-name','Updated Test');
 await page.locator('.desktop-sidebar [data-tab="screen-medical-records"]').click();
 await page.click('#record-add');await page.fill('#record-title','Test document');await page.setInputFiles('#record-file',{name:'test.pdf',mimeType:'application/pdf',buffer:Buffer.from('%PDF-test')});
 await page.locator('#record-form button[type=submit]').click();await waitText('#record-list','Test document');
 const [download]=await Promise.all([page.waitForEvent('download'),page.locator('#record-list button').filter({hasText:'Download'}).click()]);assert.equal(download.suggestedFilename(),'record.pdf');
 await page.locator('.desktop-sidebar [data-tab="screen-medicine-reminder"]').click();
 await page.click('#medicine-add');await page.fill('#medicine-name','Test medicine');await page.fill('#medicine-dosage','As prescribed');await page.fill('#medicine-time','09:00');await page.locator('#medicine-form button[type=submit]').click();await waitText('#medicine-list','Test medicine');
 page.once('dialog',d=>d.accept());await page.locator('#medicine-list button').filter({hasText:'Record taken today'}).click();await waitText('#medicine-history','TAKEN');
 await page.locator('.desktop-sidebar [data-tab="screen-dashboard"]').click();await waitText('#dashboard-user-name','Updated Test');await waitText('#dashboard-records-count','1');
 await page.click('#btn-care-symptoms');await page.fill('#analysis-search-input','Test symptom');await page.click('#wizard-symptom-next');await page.fill('#symptom-duration','1 day');await page.locator('#wizard-severity-slider').fill('3');await page.check('#symptom-consent');await page.click('#wizard-symptom-next');await waitText('#symptom-guidance','informational guidance only');
 await page.click('#result-find-hospital');await page.fill('#hospital-lat','19.08');await page.fill('#hospital-lng','72.88');await page.locator('#hospital-form button[type=submit]').click();await waitText('#hospital-status','offline data');
 await page.locator('.desktop-sidebar [data-tab="screen-dashboard"]').click();await page.click('#open-appointments');await waitText('#appointment-list','No appointments');await page.locator('#appointment-doctor option').first().waitFor({state:'attached'});const appt=new Date(Date.now()+864e5).toISOString().slice(0,10)+'T10:00';await page.fill('#appointment-time',appt);await page.locator('#appointment-form button[type=submit]').click();await waitText('#appointment-list','Pending provider confirmation');
 await page.locator('.desktop-sidebar [data-tab="screen-dashboard"]').click();await page.click('#btn-sos-shortcut');await waitText('#sos-contact','No emergency contact saved');await page.click('#sos-prepare');assert.match(await page.inputValue('#sos-draft'),/TEST ONLY/);page.once('dialog',d=>d.accept());await page.click('#record-sos');await waitText('#sos-history','Practice event');page.once('dialog',d=>d.accept());await page.locator('#sos-history button').filter({hasText:'Delete'}).click();await waitText('#sos-history','No saved events');await page.click('#sos-home');
 await page.locator('#connect-device-btn').click();await waitText('#device-list','No registered devices');await page.fill('#metric-value','72');const measureTime=await page.evaluate(()=>{const d=new Date(Date.now()-120000);return new Date(d.getTime()-d.getTimezoneOffset()*60000).toISOString().slice(0,16);});await page.fill('#metric-time',measureTime);await page.locator('#metric-form button[type=submit]').click();await waitText('#metric-list','72 bpm');await waitText('#analytics-metric-summary','1 saved');
 if(process.env.SCREENSHOT_DIR){await page.screenshot({path:path.join(process.env.SCREENSHOT_DIR,'healthai-desktop.png')});await page.setViewportSize({width:390,height:844});await page.screenshot({path:path.join(process.env.SCREENSHOT_DIR,'healthai-mobile.png')});}
 expired=true;await page.click('#dashboard-refresh');await page.locator('#screen-login.active').waitFor();await waitText('#login-status','Session expired');
 assert.equal(await page.evaluate(()=>sessionStorage.getItem('healthai.token')),null);
 assert.deepEqual(errors,[]);console.log('PASS: browser fixtures for auth, profile, documents, reminder entry, symptom consent, hospital snapshot, appointment request, SOS drill, manual metrics, analytics and 401 cleanup. No real device/API/call was used.');
 }finally{await browser.close();server.close();}
})().catch(e=>{console.error(e);server.close();process.exitCode=1;});
