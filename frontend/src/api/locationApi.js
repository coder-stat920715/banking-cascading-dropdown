import axios from 'axios'
const api=axios.create({baseURL:import.meta.env.VITE_API_BASE_URL||'http://localhost:8080/api/v1',timeout:10000})
export const getCountries=(config={})=>api.get('/countries',config).then(r=>r.data)
export const getStates=(code,config={})=>api.get(`/countries/${encodeURIComponent(code)}/states`,config).then(r=>r.data)
export const saveAddress=payload=>api.post('/customer-addresses',payload).then(r=>r.data)
