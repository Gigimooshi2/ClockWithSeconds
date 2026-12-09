import json,sys
T=1912258356
B='https://play.google.com/console/u/0/developers/9152845959777542390/app/%s/'
LAB="const lab=e=>{const l=e.closest('label')||document.querySelector('label[for=\"'+e.id+'\"]')||e.parentElement.parentElement; return ((l&&l.innerText)||'').trim();};"
def nav(app,p,w=5): return [{"name":"navigate","input":{"url":B%app+p,"tabId":T}},{"name":"computer","input":{"action":"wait","duration":w,"tabId":T}}]
def click(x,y,s): return [{"name":"computer","input":{"action":"left_click","coordinate":[x,y],"tabId":T,"action_summary":s}}]
def typ(t,s): return [{"name":"computer","input":{"action":"type","text":t,"tabId":T,"action_summary":s}}]
def wait(n): return [{"name":"computer","input":{"action":"wait","duration":n,"tabId":T}}]
def shot(sc=0.4): return [{"name":"computer","input":{"action":"screenshot","tabId":T,"scale":sc}}]
def js(code): return [{"name":"javascript_tool","input":{"action":"javascript_exec","tabId":T,"text":code}}]
BY=767
def save(x=58): return click(x,BY,"Clicks Save")+wait(4)
def nxt(): return click(52,BY,"Clicks Next")+wait(3)
def simple(app, health="'באפליקציה שלי אין תכונות בנושא בריאות'"):
    a=[]
    a+=nav(app,'app-content/privacy-policy')+click(1100,560,"Focuses the privacy policy URL field")+typ('https://sites.google.com/view/suit-apps',"Types the privacy policy URL")+save()+shot()
    a+=nav(app,'app-content/ads-declaration')+click(1100,352,"Selects Yes, the app contains ads")+save()+shot()
    a+=nav(app,'app-content/testing-credentials')+click(1100,568,"Selects no special access needed")+save()+shot()
    a+=nav(app,'app-content/government-apps')+click(1397,404,"Selects No, not a government app")+save(60)+shot()
    a+=nav(app,'app-content/finance')+js(LAB+"const c=Array.from(document.querySelectorAll('input[type=checkbox]')).find(e=>lab(e).includes('האפליקציה שלי לא מספקת תכונות פיננסיות')); if(c&&!c.checked)c.click(); c?'ticked':'missing'")+nxt()+save()+shot()
    a+=nav(app,'app-content/health')+js(LAB+"const c=Array.from(document.querySelectorAll('input[type=checkbox]')).find(e=>lab(e).includes("+health+")); if(c&&!c.checked)c.click(); c?'ticked':'missing'")+nxt()+save()+shot()
    a+=nav(app,'app-content/ad-id-declaration')+js(LAB+"const r=Array.from(document.querySelectorAll('input[type=radio]')).find(e=>lab(e)==='כן'); if(r)r.click(); await new Promise(z=>setTimeout(z,1200)); let n=0; for(const c of document.querySelectorAll('input[type=checkbox]')){const t=lab(c); if((t.startsWith('Analytics')||t.startsWith('פרסום או שיווק'))&&!c.checked){c.click();n++;}} (r?'yes ':'noradio ')+n")+save(60)+shot()
    a+=nav(app,'app-content/target-audience-content')+js(LAB+"const c=Array.from(document.querySelectorAll('input[type=checkbox]')).find(e=>lab(e).startsWith('18')); if(c&&!c.checked)c.click(); c?'ticked':'missing'")+nxt()+save()+shot()
    return a
if __name__=='__main__':
    print(json.dumps(simple(sys.argv[1])))
