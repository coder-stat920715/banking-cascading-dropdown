import {useEffect,useState} from 'react'
import {getCountries,getStates,saveAddress} from './api/locationApi'

const empty={customerName:'',countryCode:'',stateCode:'',city:'',postalCode:''}
const message=e=>e.response?.data?.message||e.message||'Request failed. Please retry.'

export default function App(){
 const [countries,setCountries]=useState([]),[states,setStates]=useState([])
 const [form,setForm]=useState(empty),[countryLoading,setCountryLoading]=useState(true)
 const [stateLoading,setStateLoading]=useState(false),[saving,setSaving]=useState(false)
 const [error,setError]=useState(''),[success,setSuccess]=useState('')

 useEffect(()=>{
  const controller=new AbortController()
  getCountries({signal:controller.signal}).then(setCountries)
   .catch(e=>{if(e.code!=='ERR_CANCELED')setError(message(e))})
   .finally(()=>{if(!controller.signal.aborted)setCountryLoading(false)})
  return ()=>controller.abort()
 },[])

 useEffect(()=>{
  if(!form.countryCode){setStates([]);setStateLoading(false);return}
  const controller=new AbortController()
  setStateLoading(true)
  getStates(form.countryCode,{signal:controller.signal})
   .then(setStates)
   .catch(e=>{if(e.code!=='ERR_CANCELED'){setStates([]);setError(message(e))}})
   .finally(()=>{if(!controller.signal.aborted)setStateLoading(false)})
  return ()=>controller.abort()
 },[form.countryCode])

 function changeCountry(e){
  setForm(old=>({...old,countryCode:e.target.value,stateCode:''}))
  setStates([]);setError('');setSuccess('')
 }
 function change(e){
  setForm(old=>({...old,[e.target.name]:e.target.value}))
  setError('');setSuccess('')
 }
 async function submit(e){
  e.preventDefault();setError('');setSuccess('')
  if(!form.countryCode||!form.stateCode){setError('Please select a country and state.');return}
  try{
   setSaving(true)
   const result=await saveAddress(form)
   setSuccess(`Address saved. Reference ID: ${result.id}`)
  }catch(err){setError(message(err))}
  finally{setSaving(false)}
 }
 const countryName=countries.find(c=>c.code===form.countryCode)?.name
 const stateName=states.find(s=>s.code===form.stateCode)?.name

 return <main className="page">
  <header className="topbar"><div className="logo">B</div><div><strong>BankWise</strong><small>CUSTOMER ONBOARDING PORTAL</small></div><span className="secure">● Secure form</span></header>
  <section className="content">
   <div className="eyebrow">CUSTOMER PROFILE　/　ADDRESS</div>
   <h1>Customer address</h1><p className="subtitle">Enter the customer's residential address details.</p>
   <form className="card" onSubmit={submit}>
    <div className="section"><div className="section-icon">⌖</div><div><h2>Residential information</h2><p>Fields marked with * are mandatory</p></div></div>
    <div className="field"><label htmlFor="customerName">Customer full name *</label><input id="customerName" name="customerName" value={form.customerName} onChange={change} placeholder="e.g. Aarav Sharma" maxLength="120" required/></div>
    <div className="grid">
     <div className="field"><label htmlFor="countryCode">Country *</label><select id="countryCode" value={form.countryCode} onChange={changeCountry} disabled={countryLoading} required><option value="">{countryLoading?'Loading countries...':'Select country'}</option>{countries.map(c=><option key={c.code} value={c.code}>{c.name}</option>)}</select><small>Choose a country to load its states.</small></div>
     <div className="field"><label htmlFor="stateCode">State / Province *</label><select id="stateCode" name="stateCode" value={form.stateCode} onChange={change} disabled={!form.countryCode||stateLoading||!states.length} required><option value="">{!form.countryCode?'Select country first':stateLoading?'Loading states...':!states.length?'No states available':'Select state'}</option>{states.map(s=><option key={s.code} value={s.code}>{s.name}</option>)}</select><small>{countryName?`Showing states in ${countryName}.`:'State depends on country.'}</small></div>
    </div>
    <div className="grid">
     <div className="field"><label htmlFor="city">City *</label><input id="city" name="city" value={form.city} onChange={change} placeholder="e.g. Kolkata" maxLength="100" required/></div>
     <div className="field"><label htmlFor="postalCode">Postal code *</label><input id="postalCode" name="postalCode" value={form.postalCode} onChange={change} placeholder="e.g. 700001" maxLength="20" required/></div>
    </div>
    {error&&<div className="alert error" role="alert">{error}</div>}
    {success&&<div className="alert success" role="status">{success}</div>}
    <div className="footer"><span>{stateName&&countryName?`${stateName}, ${countryName}`:'Country and state selection required'}</span><button disabled={saving||countryLoading||stateLoading}>{saving?'Saving...':'Save address'} <b>→</b></button></div>
   </form>
   <p className="note">Demo application · Reference data supplied by the BankWise API</p>
  </section>
 </main>
}
