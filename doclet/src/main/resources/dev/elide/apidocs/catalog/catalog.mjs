const catalogClient = "(()=>{var d={badge:\"badge\",body:\"body\",button:\"button\",control:\"control\",frame:\"frame\",glyph:\"glyph\",input:\"input\",member:\"member\",results:\"results\",signature:\"signature\"},kt={\"eld-docs-catalog-search\":[d.frame,d.input,d.results],\"eld-docs-catalog-switcher\":[d.frame],\"eld-build-attachments\":[d.frame],\"eld-build-report-preview\":[d.frame],\"eld-native-image-metadata\":[d.frame],\"eld-jvm-artifact-details\":[d.frame],\"eld-jvm-module-descriptor\":[d.frame],\"eld-api-member\":[d.frame,d.member,d.signature,d.badge],\"eld-api-signature\":[d.frame,d.signature],\"eld-api-kind-glyph\":[d.frame,d.glyph],\"eld-nullness-badge\":[d.frame,d.badge],\"eld-annotation-badge\":[d.frame,d.badge],\"eld-select\":[d.control],\"eld-playback\":[d.frame,d.body],\"eld-terminal\":[d.frame,d.body],\"eld-code-block\":[d.frame,d.body],\"eld-copy-command\":[d.frame,d.button]};var Je={guide:0,section:3,package:0,method:3,function:3,field:4,property:4,constructor:5,enumConstant:4,annotationElement:4};function ue(e,t,i=40){let s=t.trim().toLowerCase();if(!s||i===0)return[];let r=Number.isInteger(i)&&i>0?i:1/0,o=1/0,n=[];for(let a of e){let l=a[0],_=l.indexOf(\"(\"),c=(_<0?l:l.slice(0,_)).toLowerCase(),f=c.slice(c.lastIndexOf(\".\")+1),m;if(f===s||c===s||l.toLowerCase()===s)m=0;else if(f.startsWith(s))m=1;else if(c.startsWith(s))m=2;else if(o<=30)continue;else if(Qe(l,s))m=3;else if(o<=40)continue;else if(c.includes(s))m=4;else if(o<=50)continue;else if(`${a[3]}.${l}`.toLowerCase().includes(s))m=5;else if(a[4].toLowerCase().includes(s))m=6;else if(a[1].toLowerCase()===s||a[5]?.toLowerCase().includes(s))m=7;else continue;let u=m*10+(Je[a[1]]??1)+Math.min(l.length,80)/100;if(u>=o)continue;if(n.push([u,a]),n.length===r*2)n.sort((x,Xe)=>x[0]-Xe[0]),n.length=r,o=n[r-1][0]}return n.sort((a,l)=>a[0]-l[0]),n.slice(0,i).map((a)=>a[1])}function Qe(e,t){let i=\"\",s=!1,r=!1;for(let n=0;n<e.length;n++){let a=e.charCodeAt(n),l=a>=65&&a<=90,_=a>=97&&a<=122||a>=48&&a<=57;if((l||_)&&(!s||l&&r))i+=e.charAt(n).toLowerCase();s=l||_,r=_}if(i.includes(t))return!0;if(/[.(\\s]/.test(t))return!1;let o=e.toLowerCase();for(let n=o.indexOf(t);n>=0;n=o.indexOf(t,n+1))if(!n||/[.(\\s]/.test(o.charAt(n-1)))return!0;return!1}var q=globalThis,J=q.ShadowRoot&&(q.ShadyCSS===void 0||q.ShadyCSS.nativeShadow)&&\"adoptedStyleSheets\"in Document.prototype&&\"replace\"in CSSStyleSheet.prototype,Q=Symbol(),fe=new WeakMap;class G{constructor(e,t,i){if(this._$cssResult$=!0,i!==Q)throw Error(\"CSSResult is not constructable. Use `unsafeCSS` or `css` instead.\");this.cssText=e,this._strings=t}get styleSheet(){let e=this._styleSheet,t=this._strings;if(J&&e===void 0){let i=t!==void 0&&t.length===1;if(i)e=fe.get(t);if(e===void 0){if((this._styleSheet=e=new CSSStyleSheet).replaceSync(this.cssText),i)fe.set(t,e)}}return e}toString(){return this.cssText}}var Ge=(e)=>{if(e._$cssResult$===!0)return e.cssText;else if(typeof e===\"number\")return e;else throw Error(`Value passed to 'css' function must be a 'css' function result: ${e}. Use 'unsafeCSS' to pass non-literal values, but take care to ensure page security.`)},Ze=(e)=>new G(typeof e===\"string\"?e:String(e),void 0,Q),me=(e,...t)=>{let i=e.length===1?e[0]:t.reduce((s,r,o)=>s+Ge(r)+e[o+1],e[0]);return new G(i,e,Q)},_e=(e,t)=>{if(J)e.adoptedStyleSheets=t.map((i)=>i instanceof CSSStyleSheet?i:i.styleSheet);else for(let i of t){let s=document.createElement(\"style\"),r=q.litNonce;if(r!==void 0)s.setAttribute(\"nonce\",r);s.textContent=i.cssText,e.appendChild(s)}},et=(e)=>{let t=\"\";for(let i of e.cssRules)t+=i.cssText;return Ze(t)},Z=J?(e)=>e:(e)=>e instanceof CSSStyleSheet?et(e):e;var{is:tt,defineProperty:it,getOwnPropertyDescriptor:ge,getOwnPropertyNames:st,getOwnPropertySymbols:rt,getPrototypeOf:ye}=Object,nt=!1,g=globalThis;if(nt)g.customElements??=customElements;var y=!0,S,be=g.trustedTypes,ot=be?be.emptyScript:\"\",Ee=y?g.reactiveElementPolyfillSupportDevMode:g.reactiveElementPolyfillSupport;if(y)g.litIssuedWarnings??=new Set,S=(e,t)=>{if(t+=` See https://lit.dev/msg/${e} for more information.`,!g.litIssuedWarnings.has(t)&&!g.litIssuedWarnings.has(e))console.warn(t),g.litIssuedWarnings.add(t)},queueMicrotask(()=>{if(S(\"dev-mode\",\"Lit is in dev mode. Not recommended for production!\"),g.ShadyDOM?.inUse&&Ee===void 0)S(\"polyfill-support-missing\",\"Shadow DOM is being polyfilled via `ShadyDOM` but the `polyfill-support` module has not been loaded.\")});var at=y?(e)=>{if(!g.emitLitDebugLogEvents)return;g.dispatchEvent(new CustomEvent(\"lit-debug\",{detail:e}))}:void 0,M=(e,t)=>e,ee={toAttribute(e,t){switch(t){case Boolean:e=e?ot:null;break;case Object:case Array:e=e==null?e:JSON.stringify(e);break}return e},fromAttribute(e,t){let i=e;switch(t){case Boolean:i=e!==null;break;case Number:i=e===null?null:Number(e);break;case Object:case Array:try{i=JSON.parse(e)}catch(s){i=null}break}return i}},Se=(e,t)=>!tt(e,t),$e={attribute:!0,type:String,converter:ee,reflect:!1,useDefault:!1,hasChanged:Se};Symbol.metadata??=Symbol(\"metadata\");g.litPropertyMetadata??=new WeakMap;class b extends HTMLElement{static addInitializer(e){this.__prepare(),(this._initializers??=[]).push(e)}static get observedAttributes(){return this.finalize(),this.__attributeToPropertyMap&&[...this.__attributeToPropertyMap.keys()]}static createProperty(e,t=$e){if(t.state)t.attribute=!1;if(this.__prepare(),this.prototype.hasOwnProperty(e))t=Object.create(t),t.wrapped=!0;if(this.elementProperties.set(e,t),!t.noAccessor){let i=y?Symbol.for(`${String(e)} (@property() cache)`):Symbol(),s=this.getPropertyDescriptor(e,i,t);if(s!==void 0)it(this.prototype,e,s)}}static getPropertyDescriptor(e,t,i){let{get:s,set:r}=ge(this.prototype,e)??{get(){return this[t]},set(o){this[t]=o}};if(y&&s==null){if(\"value\"in(ge(this.prototype,e)??{}))throw Error(`Field ${JSON.stringify(String(e))} on ${this.name} was declared as a reactive property but it's actually declared as a value on the prototype. Usually this is due to using @property or @state on a method.`);S(\"reactive-property-without-getter\",`Field ${JSON.stringify(String(e))} on ${this.name} was declared as a reactive property but it does not have a getter. This will be an error in a future version of Lit.`)}return{get:s,set(o){let n=s?.call(this);r?.call(this,o),this.requestUpdate(e,n,i)},configurable:!0,enumerable:!0}}static getPropertyOptions(e){return this.elementProperties.get(e)??$e}static __prepare(){if(this.hasOwnProperty(M(\"elementProperties\",this)))return;let e=ye(this);if(e.finalize(),e._initializers!==void 0)this._initializers=[...e._initializers];this.elementProperties=new Map(e.elementProperties)}static finalize(){if(this.hasOwnProperty(M(\"finalized\",this)))return;if(this.finalized=!0,this.__prepare(),this.hasOwnProperty(M(\"properties\",this))){let t=this.properties,i=[...st(t),...rt(t)];for(let s of i)this.createProperty(s,t[s])}let e=this[Symbol.metadata];if(e!==null){let t=litPropertyMetadata.get(e);if(t!==void 0)for(let[i,s]of t)this.elementProperties.set(i,s)}this.__attributeToPropertyMap=new Map;for(let[t,i]of this.elementProperties){let s=this.__attributeNameForProperty(t,i);if(s!==void 0)this.__attributeToPropertyMap.set(s,t)}if(this.elementStyles=this.finalizeStyles(this.styles),y){if(this.hasOwnProperty(\"createProperty\"))S(\"no-override-create-property\",\"Overriding ReactiveElement.createProperty() is deprecated. The override will not be called with standard decorators\");if(this.hasOwnProperty(\"getPropertyDescriptor\"))S(\"no-override-get-property-descriptor\",\"Overriding ReactiveElement.getPropertyDescriptor() is deprecated. The override will not be called with standard decorators\")}}static finalizeStyles(e){let t=[];if(Array.isArray(e)){let i=new Set(e.flat(1/0).reverse());for(let s of i)t.unshift(Z(s))}else if(e!==void 0)t.push(Z(e));return t}static __attributeNameForProperty(e,t){let i=t.attribute;return i===!1?void 0:typeof i===\"string\"?i:typeof e===\"string\"?e.toLowerCase():void 0}constructor(){super();this.__instanceProperties=void 0,this.isUpdatePending=!1,this.hasUpdated=!1,this.__reflectingProperty=null,this.__initialize()}__initialize(){this.__updatePromise=new Promise((e)=>this.enableUpdating=e),this._$changedProperties=new Map,this.__saveInstanceProperties(),this.requestUpdate(),this.constructor._initializers?.forEach((e)=>e(this))}addController(e){if((this.__controllers??=new Set).add(e),this.renderRoot!==void 0&&this.isConnected)e.hostConnected?.()}removeController(e){this.__controllers?.delete(e)}__saveInstanceProperties(){let e=new Map,t=this.constructor.elementProperties;for(let i of t.keys())if(this.hasOwnProperty(i))e.set(i,this[i]),delete this[i];if(e.size>0)this.__instanceProperties=e}createRenderRoot(){let e=this.shadowRoot??this.attachShadow(this.constructor.shadowRootOptions);return _e(e,this.constructor.elementStyles),e}connectedCallback(){this.renderRoot??=this.createRenderRoot(),this.enableUpdating(!0),this.__controllers?.forEach((e)=>e.hostConnected?.())}enableUpdating(e){}disconnectedCallback(){this.__controllers?.forEach((e)=>e.hostDisconnected?.())}attributeChangedCallback(e,t,i){this._$attributeToProperty(e,i)}__propertyToAttribute(e,t){let s=this.constructor.elementProperties.get(e),r=this.constructor.__attributeNameForProperty(e,s);if(r!==void 0&&s.reflect===!0){let n=(s.converter?.toAttribute!==void 0?s.converter:ee).toAttribute(t,s.type);if(y&&this.constructor.enabledWarnings.includes(\"migration\")&&n===void 0)S(\"undefined-attribute-value\",`The attribute value for the ${e} property is undefined on element ${this.localName}. The attribute will be removed, but in the previous version of \\`ReactiveElement\\`, the attribute would not have changed.`);if(this.__reflectingProperty=e,n==null)this.removeAttribute(r);else this.setAttribute(r,n);this.__reflectingProperty=null}}_$attributeToProperty(e,t){let i=this.constructor,s=i.__attributeToPropertyMap.get(e);if(s!==void 0&&this.__reflectingProperty!==s){let r=i.getPropertyOptions(s),o=typeof r.converter===\"function\"?{fromAttribute:r.converter}:r.converter?.fromAttribute!==void 0?r.converter:ee;this.__reflectingProperty=s;let n=o.fromAttribute(t,r.type);this[s]=n??this.__defaultValues?.get(s)??n,this.__reflectingProperty=null}}requestUpdate(e,t,i,s=!1,r){if(e!==void 0){if(y&&e instanceof Event)S(\"\",\"The requestUpdate() method was called with an Event as the property name. This is probably a mistake caused by binding this.requestUpdate as an event listener. Instead bind a function that will call it with no arguments: () => this.requestUpdate()\");let o=this.constructor;if(s===!1)r=this[e];if(i??=o.getPropertyOptions(e),(i.hasChanged??Se)(r,t)||i.useDefault&&i.reflect&&r===this.__defaultValues?.get(e)&&!this.hasAttribute(o.__attributeNameForProperty(e,i)))this._$changeProperty(e,t,i);else return}if(this.isUpdatePending===!1)this.__updatePromise=this.__enqueueUpdate()}_$changeProperty(e,t,{useDefault:i,reflect:s,wrapped:r},o){if(i&&!(this.__defaultValues??=new Map).has(e)){if(this.__defaultValues.set(e,o??t??this[e]),r!==!0||o!==void 0)return}if(!this._$changedProperties.has(e)){if(!this.hasUpdated&&!i)t=void 0;this._$changedProperties.set(e,t)}if(s===!0&&this.__reflectingProperty!==e)(this.__reflectingProperties??=new Set).add(e)}async __enqueueUpdate(){this.isUpdatePending=!0;try{await this.__updatePromise}catch(t){Promise.reject(t)}let e=this.scheduleUpdate();if(e!=null)await e;return!this.isUpdatePending}scheduleUpdate(){let e=this.performUpdate();if(y&&this.constructor.enabledWarnings.includes(\"async-perform-update\")&&typeof e?.then===\"function\")S(\"async-perform-update\",`Element ${this.localName} returned a Promise from performUpdate(). This behavior is deprecated and will be removed in a future version of ReactiveElement.`);return e}performUpdate(){if(!this.isUpdatePending)return;if(at?.({kind:\"update\"}),!this.hasUpdated){if(this.renderRoot??=this.createRenderRoot(),y){let r=[...this.constructor.elementProperties.keys()].filter((o)=>this.hasOwnProperty(o)&&(o in ye(this)));if(r.length)throw Error(`The following properties on element ${this.localName} will not trigger updates as expected because they are set using class fields: ${r.join(\", \")}. Native class fields and some compiled output will overwrite accessors used for detecting changes. See https://lit.dev/msg/class-field-shadowing for more information.`)}if(this.__instanceProperties){for(let[s,r]of this.__instanceProperties)this[s]=r;this.__instanceProperties=void 0}let i=this.constructor.elementProperties;if(i.size>0)for(let[s,r]of i){let{wrapped:o}=r,n=this[s];if(o===!0&&!this._$changedProperties.has(s)&&n!==void 0)this._$changeProperty(s,void 0,r,n)}}let e=!1,t=this._$changedProperties;try{if(e=this.shouldUpdate(t),e)this.willUpdate(t),this.__controllers?.forEach((i)=>i.hostUpdate?.()),this.update(t);else this.__markUpdated()}catch(i){throw e=!1,this.__markUpdated(),i}if(e)this._$didUpdate(t)}willUpdate(e){}_$didUpdate(e){if(this.__controllers?.forEach((t)=>t.hostUpdated?.()),!this.hasUpdated)this.hasUpdated=!0,this.firstUpdated(e);if(this.updated(e),y&&this.isUpdatePending&&this.constructor.enabledWarnings.includes(\"change-in-update\"))S(\"change-in-update\",`Element ${this.localName} scheduled an update (generally because a property was set) after an update completed, causing a new update to be scheduled. This is inefficient and should be avoided unless the next update can only be scheduled as a side effect of the previous update.`)}__markUpdated(){this._$changedProperties=new Map,this.isUpdatePending=!1}get updateComplete(){return this.getUpdateComplete()}getUpdateComplete(){return this.__updatePromise}shouldUpdate(e){return!0}update(e){this.__reflectingProperties&&=this.__reflectingProperties.forEach((t)=>this.__propertyToAttribute(t,this[t])),this.__markUpdated()}updated(e){}firstUpdated(e){}}b.elementStyles=[];b.shadowRootOptions={mode:\"open\"};b[M(\"elementProperties\",b)]=new Map;b[M(\"finalized\",b)]=new Map;Ee?.({ReactiveElement:b});if(y){b.enabledWarnings=[\"change-in-update\",\"async-perform-update\"];let e=function(t){if(!t.hasOwnProperty(M(\"enabledWarnings\",t)))t.enabledWarnings=t.enabledWarnings.slice()};b.enableWarning=function(t){if(e(this),!this.enabledWarnings.includes(t))this.enabledWarnings.push(t)},b.disableWarning=function(t){e(this);let i=this.enabledWarnings.indexOf(t);if(i>=0)this.enabledWarnings.splice(i,1)}}(g.reactiveElementVersions??=[]).push(\"2.1.2\");if(y&&g.reactiveElementVersions.length>1)queueMicrotask(()=>{S(\"multiple-versions\",\"Multiple versions of Lit loaded. Loading multiple versions is not recommended.\")});var E=globalThis,h=(e)=>{if(!E.emitLitDebugLogEvents)return;E.dispatchEvent(new CustomEvent(\"lit-debug\",{detail:e}))},lt=0,L;E.litIssuedWarnings??=new Set,L=(e,t)=>{if(t+=e?` See https://lit.dev/msg/${e} for more information.`:\"\",!E.litIssuedWarnings.has(t)&&!E.litIssuedWarnings.has(e))console.warn(t),E.litIssuedWarnings.add(t)},queueMicrotask(()=>{L(\"dev-mode\",\"Lit is in dev mode. Not recommended for production!\")});var w=E.ShadyDOM?.inUse&&E.ShadyDOM?.noPatch===!0?E.ShadyDOM.wrap:(e)=>e,F=E.trustedTypes,we=F?F.createPolicy(\"lit-html\",{createHTML:(e)=>e}):void 0,dt=(e)=>e,X=(e,t,i)=>dt,ct=(e)=>{if(v!==X)throw Error(\"Attempted to overwrite existing lit-html security policy. setSanitizeDOMValueFactory should be called at most once.\");v=e},ht=()=>{v=X},ne=(e,t,i)=>v(e,t,i),De=\"$lit$\",T=`lit$${Math.random().toFixed(9).slice(2)}$`,ke=\"?\"+T,pt=`<${ke}>`,k=document,I=()=>k.createComment(\"\"),z=(e)=>e===null||typeof e!=\"object\"&&typeof e!=\"function\",oe=Array.isArray,ut=(e)=>oe(e)||typeof e?.[Symbol.iterator]===\"function\",te=`[ \t\n\\f\\r]`,ft=`[^ \t\n\\f\\r\"'\\`<>=]`,mt=`[^\\\\s\"'>=/]`,U=/<(?:(!--|\\/[^a-zA-Z])|(\\/?[a-zA-Z][^>\\s]*)|(\\/?$))/g,xe=1,ie=2,_t=3,Te=/-->/g,Pe=/>/g,O=new RegExp(`>|${te}(?:(${mt}+)(${te}*=${te}*(?:${ft}|(\"|')|))|$)`,\"g\"),gt=0,Ce=1,yt=2,Oe=3,se=/'/g,re=/\"/g,ve=/^(?:script|style|textarea|title)$/i,bt=1,K=2,j=3,ae=1,Y=2,$t=3,Et=4,St=5,le=6,wt=7,de=(e)=>(t,...i)=>{if(t.some((s)=>s===void 0))console.warn(`Some template strings are undefined.\nThis is probably caused by illegal octal escape sequences.`);if(i.some((s)=>s?._$litStatic$))L(\"\",`Static values 'literal' or 'unsafeStatic' cannot be used as values to non-static templates.\nPlease use the static 'html' tag function. See https://lit.dev/docs/templates/expressions/#static-expressions`);return{[\"_$litType$\"]:e,strings:t,values:i}},A=de(bt),Lt=de(K),It=de(j),P=Symbol.for(\"lit-noChange\"),p=Symbol.for(\"lit-nothing\"),Ne=new WeakMap,D=k.createTreeWalker(k,129),v=X;function Ae(e,t){if(!oe(e)||!e.hasOwnProperty(\"raw\")){let i=\"invalid template strings array\";throw i=`\n          Internal Error: expected template strings to be an array\n          with a 'raw' field. Faking a template strings array by\n          calling html or svg like an ordinary function is effectively\n          the same as calling unsafeHtml and can lead to major security\n          issues, e.g. opening your code up to XSS attacks.\n          If you're using the html or svg tagged template functions normally\n          and still seeing this error, please file a bug at\n          https://github.com/lit/lit/issues/new?template=bug_report.md\n          and include information about your build tooling, if any.\n        `.trim().replace(/\\n */g,`\n`),Error(i)}return we!==void 0?we.createHTML(t):t}var xt=(e,t)=>{let i=e.length-1,s=[],r=t===K?\"<svg>\":t===j?\"<math>\":\"\",o,n=U;for(let l=0;l<i;l++){let _=e[l],c=-1,f,m=0,u;while(m<_.length){if(n.lastIndex=m,u=n.exec(_),u===null)break;if(m=n.lastIndex,n===U){if(u[xe]===\"!--\")n=Te;else if(u[xe]!==void 0)n=Pe;else if(u[ie]!==void 0){if(ve.test(u[ie]))o=new RegExp(`</${u[ie]}`,\"g\");n=O}else if(u[_t]!==void 0)throw Error(\"Bindings in tag names are not supported. Please use static templates instead. See https://lit.dev/docs/templates/expressions/#static-expressions\")}else if(n===O)if(u[gt]===\">\")n=o??U,c=-1;else if(u[Ce]===void 0)c=-2;else c=n.lastIndex-u[yt].length,f=u[Ce],n=u[Oe]===void 0?O:u[Oe]==='\"'?re:se;else if(n===re||n===se)n=O;else if(n===Te||n===Pe)n=U;else n=O,o=void 0}console.assert(c===-1||n===O||n===se||n===re,\"unexpected parse state B\");let x=n===O&&e[l+1].startsWith(\"/>\")?\" \":\"\";r+=n===U?_+pt:c>=0?(s.push(f),_.slice(0,c)+De+_.slice(c))+T+x:_+T+(c===-2?l:x)}let a=r+(e[i]||\"<?>\")+(t===K?\"</svg>\":t===j?\"</math>\":\"\");return[Ae(e,a),s]};class H{constructor({strings:e,[\"_$litType$\"]:t},i){this.parts=[];let s,r=0,o=0,n=e.length-1,a=this.parts,[l,_]=xt(e,t);if(this.el=H.createElement(l,i),D.currentNode=this.el.content,t===K||t===j){let c=this.el.content.firstChild;c.replaceWith(...c.childNodes)}while((s=D.nextNode())!==null&&a.length<n){if(s.nodeType===1){{let c=s.localName;if(/^(?:textarea|template)$/i.test(c)&&s.innerHTML.includes(T)){let f=`Expressions are not supported inside \\`${c}\\` elements. See https://lit.dev/msg/expression-in-${c} for more information.`;if(c===\"template\")throw Error(f);else L(\"\",f)}}if(s.hasAttributes()){for(let c of s.getAttributeNames())if(c.endsWith(De)){let f=_[o++],u=s.getAttribute(c).split(T),x=/([.?@])?(.*)/.exec(f);a.push({type:ae,index:r,name:x[2],strings:u,ctor:x[1]===\".\"?Re:x[1]===\"?\"?Ue:x[1]===\"@\"?Ve:B}),s.removeAttribute(c)}else if(c.startsWith(T))a.push({type:le,index:r}),s.removeAttribute(c)}if(ve.test(s.tagName)){let c=s.textContent.split(T),f=c.length-1;if(f>0){s.textContent=F?F.emptyScript:\"\";for(let m=0;m<f;m++)s.append(c[m],I()),D.nextNode(),a.push({type:Y,index:++r});s.append(c[f],I())}}}else if(s.nodeType===8)if(s.data===ke)a.push({type:Y,index:r});else{let f=-1;while((f=s.data.indexOf(T,f+1))!==-1)a.push({type:wt,index:r}),f+=T.length-1}r++}if(_.length!==o)throw Error('Detected duplicate attribute bindings. This occurs if your template has duplicate attributes on an element tag. For example \"<input ?disabled=${true} ?disabled=${false}>\" contains a duplicate \"disabled\" attribute. The error was detected in the following template: \\n`'+e.join(\"${...}\")+\"`\");h&&h({kind:\"template prep\",template:this,clonableTemplate:this.el,parts:this.parts,strings:e})}static createElement(e,t){let i=k.createElement(\"template\");return i.innerHTML=e,i}}function R(e,t,i=e,s){if(t===P)return t;let r=s!==void 0?i.__directives?.[s]:i.__directive,o=z(t)?void 0:t._$litDirective$;if(r?.constructor!==o){if(r?._$notifyDirectiveConnectionChanged?.(!1),o===void 0)r=void 0;else r=new o(e),r._$initialize(e,i,s);if(s!==void 0)(i.__directives??=[])[s]=r;else i.__directive=r}if(r!==void 0)t=R(e,r._$resolve(e,t.values),r,s);return t}class Me{constructor(e,t){this._$parts=[],this._$disconnectableChildren=void 0,this._$template=e,this._$parent=t}get parentNode(){return this._$parent.parentNode}get _$isConnected(){return this._$parent._$isConnected}_clone(e){let{el:{content:t},parts:i}=this._$template,s=(e?.creationScope??k).importNode(t,!0);D.currentNode=s;let r=D.nextNode(),o=0,n=0,a=i[0];while(a!==void 0){if(o===a.index){let l;if(a.type===Y)l=new W(r,r.nextSibling,this,e);else if(a.type===ae)l=new a.ctor(r,a.name,a.strings,this,e);else if(a.type===le)l=new Le(r,this,e);this._$parts.push(l),a=i[++n]}if(o!==a?.index)r=D.nextNode(),o++}return D.currentNode=k,s}_update(e){let t=0;for(let i of this._$parts){if(i!==void 0)if(h&&h({kind:\"set part\",part:i,value:e[t],valueIndex:t,values:e,templateInstance:this}),i.strings!==void 0)i._$setValue(e,i,t),t+=i.strings.length-2;else i._$setValue(e[t]);t++}}}class W{get _$isConnected(){return this._$parent?._$isConnected??this.__isConnected}constructor(e,t,i,s){this.type=Y,this._$committedValue=p,this._$disconnectableChildren=void 0,this._$startNode=e,this._$endNode=t,this._$parent=i,this.options=s,this.__isConnected=s?.isConnected??!0,this._textSanitizer=void 0}get parentNode(){let e=w(this._$startNode).parentNode,t=this._$parent;if(t!==void 0&&e?.nodeType===11)e=t.parentNode;return e}get startNode(){return this._$startNode}get endNode(){return this._$endNode}_$setValue(e,t=this){if(this.parentNode===null)throw Error(\"This `ChildPart` has no `parentNode` and therefore cannot accept a value. This likely means the element containing the part was manipulated in an unsupported way outside of Lit's control such that the part's marker nodes were ejected from DOM. For example, setting the element's `innerHTML` or `textContent` can do this.\");if(e=R(this,e,t),z(e)){if(e===p||e==null||e===\"\"){if(this._$committedValue!==p)h&&h({kind:\"commit nothing to child\",start:this._$startNode,end:this._$endNode,parent:this._$parent,options:this.options}),this._$clear();this._$committedValue=p}else if(e!==this._$committedValue&&e!==P)this._commitText(e)}else if(e._$litType$!==void 0)this._commitTemplateResult(e);else if(e.nodeType!==void 0){if(this.options?.host===e){this._commitText(\"[probable mistake: rendered a template's host in itself (commonly caused by writing ${this} in a template]\"),console.warn(\"Attempted to render the template host\",e,\"inside itself. This is almost always a mistake, and in dev mode \",\"we render some warning text. In production however, we'll \",\"render it, which will usually result in an error, and sometimes \",\"in the element disappearing from the DOM.\");return}this._commitNode(e)}else if(ut(e))this._commitIterable(e);else this._commitText(e)}_insert(e){return w(w(this._$startNode).parentNode).insertBefore(e,this._$endNode)}_commitNode(e){if(this._$committedValue!==e){if(this._$clear(),v!==X){let t=this._$startNode.parentNode?.nodeName;if(t===\"STYLE\"||t===\"SCRIPT\"){let i=\"Forbidden\";if(t===\"STYLE\")i=\"Lit does not support binding inside style nodes. This is a security risk, as style injection attacks can exfiltrate data and spoof UIs. Consider instead using css`...` literals to compose styles, and do dynamic styling with css custom properties, ::parts, <slot>s, and by mutating the DOM rather than stylesheets.\";else i=\"Lit does not support binding inside script nodes. This is a security risk, as it could allow arbitrary code execution.\";throw Error(i)}}h&&h({kind:\"commit node\",start:this._$startNode,parent:this._$parent,value:e,options:this.options}),this._$committedValue=this._insert(e)}}_commitText(e){if(this._$committedValue!==p&&z(this._$committedValue)){let t=w(this._$startNode).nextSibling;if(this._textSanitizer===void 0)this._textSanitizer=ne(t,\"data\",\"property\");e=this._textSanitizer(e),h&&h({kind:\"commit text\",node:t,value:e,options:this.options}),t.data=e}else{let t=k.createTextNode(\"\");if(this._commitNode(t),this._textSanitizer===void 0)this._textSanitizer=ne(t,\"data\",\"property\");e=this._textSanitizer(e),h&&h({kind:\"commit text\",node:t,value:e,options:this.options}),t.data=e}this._$committedValue=e}_commitTemplateResult(e){let{values:t,[\"_$litType$\"]:i}=e,s=typeof i===\"number\"?this._$getTemplate(e):(i.el===void 0&&(i.el=H.createElement(Ae(i.h,i.h[0]),this.options)),i);if(this._$committedValue?._$template===s)h&&h({kind:\"template updating\",template:s,instance:this._$committedValue,parts:this._$committedValue._$parts,options:this.options,values:t}),this._$committedValue._update(t);else{let r=new Me(s,this),o=r._clone(this.options);h&&h({kind:\"template instantiated\",template:s,instance:r,parts:r._$parts,options:this.options,fragment:o,values:t}),r._update(t),h&&h({kind:\"template instantiated and updated\",template:s,instance:r,parts:r._$parts,options:this.options,fragment:o,values:t}),this._commitNode(o),this._$committedValue=r}}_$getTemplate(e){let t=Ne.get(e.strings);if(t===void 0)Ne.set(e.strings,t=new H(e));return t}_commitIterable(e){if(!oe(this._$committedValue))this._$committedValue=[],this._$clear();let t=this._$committedValue,i=0,s;for(let r of e){if(i===t.length)t.push(s=new W(this._insert(I()),this._insert(I()),this,this.options));else s=t[i];s._$setValue(r),i++}if(i<t.length)this._$clear(s&&w(s._$endNode).nextSibling,i),t.length=i}_$clear(e=w(this._$startNode).nextSibling,t){this._$notifyConnectionChanged?.(!1,!0,t);while(e!==this._$endNode){let i=w(e).nextSibling;w(e).remove(),e=i}}setConnected(e){if(this._$parent===void 0)this.__isConnected=e,this._$notifyConnectionChanged?.(e);else throw Error(\"part.setConnected() may only be called on a RootPart returned from render().\")}}class B{get tagName(){return this.element.tagName}get _$isConnected(){return this._$parent._$isConnected}constructor(e,t,i,s,r){if(this.type=ae,this._$committedValue=p,this._$disconnectableChildren=void 0,this.element=e,this.name=t,this._$parent=s,this.options=r,i.length>2||i[0]!==\"\"||i[1]!==\"\")this._$committedValue=Array(i.length-1).fill(new String),this.strings=i;else this._$committedValue=p;this._sanitizer=void 0}_$setValue(e,t=this,i,s){let r=this.strings,o=!1;if(r===void 0){if(e=R(this,e,t,0),o=!z(e)||e!==this._$committedValue&&e!==P,o)this._$committedValue=e}else{let n=e;e=r[0];let a,l;for(a=0;a<r.length-1;a++){if(l=R(this,n[i+a],t,a),l===P)l=this._$committedValue[a];if(o||=!z(l)||l!==this._$committedValue[a],l===p)e=p;else if(e!==p)e+=(l??\"\")+r[a+1];this._$committedValue[a]=l}}if(o&&!s)this._commitValue(e)}_commitValue(e){if(e===p)w(this.element).removeAttribute(this.name);else{if(this._sanitizer===void 0)this._sanitizer=v(this.element,this.name,\"attribute\");e=this._sanitizer(e??\"\"),h&&h({kind:\"commit attribute\",element:this.element,name:this.name,value:e,options:this.options}),w(this.element).setAttribute(this.name,e??\"\")}}}class Re extends B{constructor(){super(...arguments);this.type=$t}_commitValue(e){if(this._sanitizer===void 0)this._sanitizer=v(this.element,this.name,\"property\");e=this._sanitizer(e),h&&h({kind:\"commit property\",element:this.element,name:this.name,value:e,options:this.options}),this.element[this.name]=e===p?void 0:e}}class Ue extends B{constructor(){super(...arguments);this.type=Et}_commitValue(e){h&&h({kind:\"commit boolean attribute\",element:this.element,name:this.name,value:!!(e&&e!==p),options:this.options}),w(this.element).toggleAttribute(this.name,!!e&&e!==p)}}class Ve extends B{constructor(e,t,i,s,r){super(e,t,i,s,r);if(this.type=St,this.strings!==void 0)throw Error(`A \\`<${e.localName}>\\` has a \\`@${t}=...\\` listener with invalid content. Event listeners in templates must have exactly one expression and no surrounding text.`)}_$setValue(e,t=this){if(e=R(this,e,t,0)??p,e===P)return;let i=this._$committedValue,s=e===p&&i!==p||e.capture!==i.capture||e.once!==i.once||e.passive!==i.passive,r=e!==p&&(i===p||s);if(h&&h({kind:\"commit event listener\",element:this.element,name:this.name,value:e,options:this.options,removeListener:s,addListener:r,oldListener:i}),s)this.element.removeEventListener(this.name,this,i);if(r)this.element.addEventListener(this.name,this,e);this._$committedValue=e}handleEvent(e){if(typeof this._$committedValue===\"function\")this._$committedValue.call(this.options?.host??this.element,e);else this._$committedValue.handleEvent(e)}}class Le{constructor(e,t,i){this.element=e,this.type=le,this._$disconnectableChildren=void 0,this._$parent=t,this.options=i}get _$isConnected(){return this._$parent._$isConnected}_$setValue(e){h&&h({kind:\"commit to element binding\",element:this.element,value:e,options:this.options}),R(this,e)}}var Tt=E.litHtmlPolyfillSupportDevMode;Tt?.(H,W);(E.litHtmlVersions??=[]).push(\"3.3.3\");if(E.litHtmlVersions.length>1)queueMicrotask(()=>{L(\"multiple-versions\",\"Multiple versions of Lit loaded. Loading multiple versions is not recommended.\")});var V=(e,t,i)=>{if(t==null)throw TypeError(`The container to render into may not be ${t}`);let s=lt++,r=i?.renderBefore??t,o=r._$litPart$;if(h&&h({kind:\"begin render\",id:s,value:e,container:t,options:i,part:o}),o===void 0){let n=i?.renderBefore??null;r._$litPart$=o=new W(t.insertBefore(I(),n),n,void 0,i??{})}return o._$setValue(e),h&&h({kind:\"end render\",id:s,value:e,container:t,options:i,part:o}),o};V.setSanitizer=ct,V.createSanitizer=ne,V._testOnlyClearSanitizerFactoryDoNotCallOrElse=ht;var Pt=(e,t)=>e,ce=!0,C=globalThis,Ie;if(ce)C.litIssuedWarnings??=new Set,Ie=(e,t)=>{if(t+=` See https://lit.dev/msg/${e} for more information.`,!C.litIssuedWarnings.has(t)&&!C.litIssuedWarnings.has(e))console.warn(t),C.litIssuedWarnings.add(t)};class N extends b{constructor(){super(...arguments);this.renderOptions={host:this},this.__childPart=void 0}createRenderRoot(){let e=super.createRenderRoot();return this.renderOptions.renderBefore??=e.firstChild,e}update(e){let t=this.render();if(!this.hasUpdated)this.renderOptions.isConnected=this.isConnected;super.update(e),this.__childPart=V(t,this.renderRoot,this.renderOptions)}connectedCallback(){super.connectedCallback(),this.__childPart?.setConnected(!0)}disconnectedCallback(){super.disconnectedCallback(),this.__childPart?.setConnected(!1)}render(){return P}}N._$litElement$=!0;N[Pt(\"finalized\",N)]=!0;C.litElementHydrateSupport?.({LitElement:N});var Ct=ce?C.litElementPolyfillSupportDevMode:C.litElementPolyfillSupport;Ct?.({LitElement:N});(C.litElementVersions??=[]).push(\"4.2.2\");if(ce&&C.litElementVersions.length>1)queueMicrotask(()=>{Ie(\"multiple-versions\",\"Multiple versions of Lit loaded. Loading multiple versions is not recommended.\")});var ze={ATTRIBUTE:1,CHILD:2,PROPERTY:3,BOOLEAN_ATTRIBUTE:4,EVENT:5,ELEMENT:6},He=(e)=>(...t)=>({[\"_$litDirective$\"]:e,values:t});class he{constructor(e){}get _$isConnected(){return this._$parent._$isConnected}_$initialize(e,t,i){this.__part=e,this._$parent=t,this.__attributeIndex=i}_$resolve(e,t){return this.update(e,t)}update(e,t){return this.render(...t)}}var We=\"important\",Be=\" !\"+We,Ot=0-Be.length;class qe extends he{constructor(e){super(e);if(e.type!==ze.ATTRIBUTE||e.name!==\"style\"||e.strings?.length>2)throw Error(\"The `styleMap` directive must be used in the `style` attribute and must be the only part in the attribute.\")}render(e){return Object.keys(e).reduce((t,i)=>{let s=e[i];if(s==null)return t;return i=i.includes(\"-\")?i:i.replace(/(?:^(webkit|moz|ms|o)|)(?=[A-Z])/g,\"-$&\").toLowerCase(),t+`${i}:${s};`},\"\")}update(e,[t]){let{style:i}=e.element;if(this._previousStyleProperties===void 0)return this._previousStyleProperties=new Set(Object.keys(t)),this.render(t);for(let s of this._previousStyleProperties)if(t[s]==null)if(this._previousStyleProperties.delete(s),s.includes(\"-\"))i.removeProperty(s);else i[s]=null;for(let s in t){let r=t[s];if(r!=null){this._previousStyleProperties.add(s);let o=typeof r===\"string\"&&r.endsWith(Be);if(s.includes(\"-\")||o)i.setProperty(s,o?r.slice(0,Ot):r,o?We:\"\");else i[s]=r}}return P}}var Nt=He(qe);function Fe(e,t,i){let s=e.get(t);if(s&&s!==i)throw Error(\"Conflicting \"+t);if(!s)e.define(t,i)}function Ke(e){if(!e)return p;try{let t=new URL(e,\"https://example.invalid/\");if([\"http:\",\"https:\",\"file:\",\"mailto:\"].includes(t.protocol))return e}catch{}return p}class pe extends N{static styles=me`\n    :host { display:block; min-width:0; max-width:100%; overflow-wrap:anywhere; color:inherit; }\n    :host(eld-api-kind-glyph), :host(eld-annotation-badge), :host(eld-nullness-badge),\n    :host(eld-api-signature) { display:inline; }\n    [part=frame] { display:inherit; }\n    a { color:var(--eld-doc-link, var(--primary-emphasis, LinkText)); }\n    code, pre { font-family:var(--font-mono, monospace); white-space:pre-wrap; }\n    pre { max-height:20rem; overflow:auto; }\n    summary,button { cursor:pointer; }\n    summary,button,input { padding:.5rem; }\n    section, details, [role=note] { border:1px solid var(--border, color-mix(in srgb,currentColor 24%,transparent));\n      border-radius:var(--radius-md,.5rem); padding:.6rem; margin-block:.4rem; }\n    [part=badge] { border:1px solid currentColor; border-radius:.4em; padding:.1em .4em; font-size:.9em; }\n    h2,h3,p,dl,ul { margin-block:.6em; }\n    ul,dd { padding-inline-start:1.2em; margin-inline:0; }\n    dt,strong { font-weight:600; }\n    iframe { width:100%; height:24rem; border:none; }\n    input { width:100%; font:inherit; }\n    [role=listbox] { overflow:auto; max-height:50vh; }\n    [role=option] { display:block; padding:.6rem; color:inherit; text-decoration:none; }\n    [role=option] code { color:var(--eld-doc-link, var(--primary-emphasis, LinkText)); }\n    [role=option]:is(:hover, [aria-selected=true]) code { text-decoration:underline; text-underline-offset:.2em; }\n    [aria-selected=true] { background:color-mix(in srgb,currentColor 12%,transparent); }\n    small { display:block; }\n    .sr { position:absolute; clip-path:inset(50%); width:1px; height:1px; overflow:hidden; }\n  `;render(){return A`<span part=${d.frame} @click=${this.navigate}>${this.content()}</span>`}emit(e,t){return this.dispatchEvent(new CustomEvent(e,{detail:t,bubbles:!0,composed:!0,cancelable:!0}))}navigate(e){let t=e.composedPath().find((i)=>i instanceof HTMLAnchorElement);if(t instanceof HTMLAnchorElement&&t.hasAttribute(\"href\")&&!this.emit(\"eld-navigate\",{href:t.getAttribute(\"href\")}))e.preventDefault()}}class je extends pe{static properties={label:{type:String},empty:{type:String},placeholder:{type:String},shortcut:{type:Boolean},entries:{attribute:!1}};index=[];results=[];cursor=0;query=\"\";previous;shortcutKey=(e)=>{if(!this.shortcut||e.key!==\"/\"||e.defaultPrevented||e.ctrlKey||e.altKey||e.metaKey||e.isComposing)return;let t=e.composedPath()[0];if(t instanceof HTMLElement&&(t.matches(\"input, textarea, select\")||t.isContentEditable))return;try{if(localStorage.getItem(\"apidocs-keys\")===\"off\")return}catch{}e.preventDefault(),this.previous=this.ownerDocument.activeElement,this.shadowRoot?.querySelector(\"input\")?.focus()};connectedCallback(){super.connectedCallback(),this.ownerDocument.addEventListener(\"keydown\",this.shortcutKey)}disconnectedCallback(){this.ownerDocument.removeEventListener(\"keydown\",this.shortcutKey),this.previous=void 0,this.filter(\"\"),super.disconnectedCallback()}willUpdate(e){if(e.has(\"entries\"))this.index=(this.entries??[]).map((t)=>[t.label,t.kind,t.href,[t.module,t.owner].filter(Boolean).join(\" · \"),t.summary??\"\",t.details]),this.filter(this.query)}filter(e){this.query=e.trim(),this.results=ue(this.index,this.query),this.cursor=0,this.requestUpdate()}key(e){if(e.isComposing)return;let t=e.target,i=this.results.length,s=()=>this.shadowRoot.querySelectorAll(\"a\")[this.cursor];if(e.key===\"Escape\")e.preventDefault(),t.value=\"\",this.filter(\"\"),this.previous?.focus(),this.previous=void 0;else if(i&&e.key===\"Enter\")e.preventDefault(),s()?.click();else if(i&&[\"ArrowDown\",\"ArrowUp\"].includes(e.key))e.preventDefault(),this.cursor=(this.cursor+i+(e.key===\"ArrowDown\"?1:-1))%i,this.requestUpdate(),s()?.scrollIntoView({block:\"nearest\"})}content(){let e=this.label||\"Search\";return A`<div role=\"search\"><input part=${d.input} type=\"search\" role=\"combobox\" aria-label=${e}\n      placeholder=${this.placeholder||e} autocomplete=\"off\" aria-autocomplete=\"list\"\n      aria-controls=\"results\" aria-expanded=${String(!!this.query)}\n      aria-activedescendant=${this.results.length?\"row-\"+this.cursor:p}\n      @input=${(t)=>this.filter(t.target.value)}\n      @focus=${(t)=>this.filter(t.target.value)}\n      @blur=${()=>{this.previous=void 0,this.filter(\"\")}}\n      @keydown=${this.key}>\n      <div id=\"results\" part=${d.results} role=\"listbox\" aria-label=${e} ?hidden=${!this.query}>\n        ${this.results.map(([t,i,s,r,o,n],a)=>A`<a href=${Ke(s)} role=\"option\" tabindex=\"-1\" id=${\"row-\"+a}\n            aria-selected=${String(a===this.cursor)}\n            @mousedown=${(l)=>l.preventDefault()}\n            @click=${()=>this.shadowRoot?.querySelector(\"input\")?.blur()}>\n            <code>${t}</code> ${i}<small>${r} ${o}</small>\n            ${n&&a===this.cursor?A`<pre>${n}</pre>`:null}</a>`)}\n      </div>\n      ${this.query&&!this.results.length?A`<div role=\"status\">${this.empty}</div>`:null}\n      <slot></slot></div>`}}function Ye(e=customElements){Fe(e,\"eld-docs-catalog-search\",je)}Ye();var Dt=document.querySelector(\"eld-docs-catalog-search\");Dt.entries=catalogSearch.map(([e,t,i,s,r,o,n])=>({label:e,kind:t,href:i,module:s,owner:r,summary:o,...n?{details:n}:{}}));})();\n";
import * as fs from "node:fs";
import path from "node:path";
import http from "node:http";
import os from "node:os";
import { execFileSync } from "node:child_process";

const escape = (value) =>
  String(value).replace(
    /[&<>"']/g,
    (c) =>
      ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" })[
        c
      ],
  );
const link = (href, label) => `<a href="${escape(href)}">${escape(label)}</a>`;
// The first API module supplies each version's compiled theme, including custom tokens and fonts.
// Use relative paths so copies of latest/ and offline file: catalogs remain self-contained.
function catalogPage(version, prefix, title, content) {
  const [id, module] = Object.entries(version.modules).find(([, m]) => !m.suite);
  const assets = prefix + sitePath(module, id) + "assets/";
  const has = (name) => module.files.has("assets/" + name);
  const themed = has("apidocs.css");
  const styles = ["apidocs.css", "theme.css"]
    .filter(has)
    .map((name) => `<link rel="stylesheet" href="${assets}${name}">`)
    .join("");
  const icon = has("favicon.svg")
    ? `<link rel="icon" href="${assets}favicon.svg">`
    : "";
  const logos = themed && has("logo-light.svg") && has("logo-dark.svg")
    ? ["light", "dark"].map((mode) =>
        `<img class="logo logo-${mode}" src="${assets}logo-${mode}.svg" height="24" alt="">`
      ).join("")
    : "";
  const header = themed
    ? `<header class="topbar"><a class="brand" href="${prefix}index.html">${logos}<span>${escape(version.id)}</span></a></header>`
    : "";
  const footer = `<footer><nav aria-label="Catalog">${link(prefix + "../index.html", "All versions")}${link(prefix + "index.html", "Modules · " + version.id)}</nav></footer>`;
  const style = (themed ? "" : "body{font:1rem/1.6 system-ui;color-scheme:light dark}") +
    "main,footer{box-sizing:border-box;max-inline-size:60rem;margin:2rem auto;padding:0 1rem;overflow-wrap:anywhere}footer nav{padding-block-start:1rem;border-block-start:1px solid var(--apidocs-rule,currentColor)}" +
    "nav{display:flex;gap:1rem;flex-wrap:wrap}eld-docs-catalog-search::part(input){font:inherit;color:inherit;background:var(--apidocs-surface,Canvas);border:1px solid var(--apidocs-rule-strong,currentColor);border-radius:var(--apidocs-radius,0);padding:.4rem;max-inline-size:100%}pre{white-space:pre-wrap}" +
    ".destinations{padding:0;list-style:none;display:grid;grid-template-columns:repeat(auto-fit,minmax(min(16rem,100%),1fr));gap:.75rem}" +
    ".destinations li{margin:0}.destinations a{display:flex;align-items:center;justify-content:space-between;gap:1rem;padding:1rem;border:1px solid var(--apidocs-rule-strong,currentColor);border-radius:var(--apidocs-radius,0);background:var(--apidocs-surface,Canvas);font-weight:600}" +
    ".destinations a::after{content:'→' / '';flex:none}.destinations a:is(:hover,:focus-visible){border-color:currentColor;background:var(--apidocs-accent-soft,Canvas)}" +
    "eld-docs-catalog-search:not(:defined){display:none}eld-docs-catalog-search{--eld-doc-link:var(--apidocs-link,LinkText);margin-block:1rem}eld-docs-catalog-search::part(input){box-sizing:border-box;inline-size:100%;margin-block-start:.5rem;min-block-size:44px}" +
    ".brand img{max-inline-size:50vw;object-fit:contain}main li{margin-block:.4rem}";
  return `<!doctype html><html lang="en"><head><meta charset="utf-8"><meta name="viewport" content="width=device-width,initial-scale=1"><title>${escape(title)}</title>${styles}${icon}<style>${style}</style></head><body>${header}<main><h1>${escape(title)}</h1>${content}</main>${footer}</body></html>`;
}
const list = (entries, destinations = false) =>
  (destinations ? '<ul class="destinations">' : "<ul>") + entries.map((x) => "<li>" + x + "</li>").join("") + "</ul>";
const read = (file) => fs.readFileSync(file, "utf8");
const json = (file) => JSON.parse(read(file));

function declarations(model) {
  const result = new Map();
  function add(node) {
    const signature = (node.signature ?? [])
      .filter((t) => t.kind !== "punct" || t.text.trim())
      .map((t) => (t.kind === "punct" ? t.text.replace(/\s/g, "") : t.text));
    result.set(node.id, {
      signature: JSON.stringify(signature),
      text: (node.signature ?? []).map((t) => t.text).join(""),
      deprecated: !!node.deprecated,
    });
  }
  for (const pkg of model.packages ?? []) {
    for (const type of pkg.types ?? []) {
      add(type);
      for (const member of type.members ?? []) add(member);
    }
    for (const node of [
      ...(pkg.functions ?? []),
      ...(pkg.properties ?? []),
      ...(pkg.typeAliases ?? []),
    ])
      add(node);
  }
  return result;
}

function changes(before, after) {
  const entries = [];
  for (const name of new Set([
    ...Object.keys(before.modules),
    ...Object.keys(after.modules),
  ])) {
    const old = before.modules[name],
      current = after.modules[name];
    if (!old || !current) {
      entries.push(escape((old ? "Removed module " : "Added module ") + name));
      continue;
    }
    const a = declarations(old.model),
      b = declarations(current.model);
    for (const id of new Set([...a.keys(), ...b.keys()])) {
      const x = a.get(id),
        y = b.get(id);
      const label = escape(name + " / " + id);
      if (!x || !y) entries.push((x ? "Removed " : "Added ") + label);
      else {
        if (x.signature !== y.signature)
          entries.push(
            "Changed " +
              label +
              "<pre><del>" +
              escape(x.text) +
              "</del>\n<ins>" +
              escape(y.text) +
              "</ins></pre>",
          );
        if (!x.deprecated && y.deprecated) entries.push("Deprecated " + label);
      }
    }
  }
  return entries.length ? list(entries) : "<p>No API changes.</p>";
}

function scan(dir, visit, prefix = "") {
  for (const entry of fs.readdirSync(dir, { withFileTypes: true })) {
    const name = prefix + entry.name;
    if (entry.isSymbolicLink())
      throw new Error(
        "Unexpected symbolic link: " + path.join(dir, entry.name),
      );
    if (entry.isDirectory())
      scan(path.join(dir, entry.name), visit, name + "/");
    else if (entry.isFile()) visit(name);
  }
}

function segment(id) {
  if (typeof id !== "string" || !/^[A-Za-z0-9][A-Za-z0-9._-]*$/.test(id))
    throw new Error("Invalid catalog path segment: " + id);
  return id;
}

// Build and validate symbol links before copying any catalog pages.
function guideSuites(version, manifest, work) {
  const backlinks = new Map();
  if (!Object.keys(version.suites ?? {}).length) return backlinks;
  const targets = new Map();
  for (const [id, module] of Object.entries(version.modules)) {
    for (const pkg of module.model.packages ?? []) {
      const prefix = (pkg.name || "default-package").replaceAll(".", "/") + "/";
      const register = (key, file, anchor) => {
        if (!module.files.has(file))
          throw new Error("Missing declaration page: " + file);
        targets.set(
          "api/" + id + "/" + key,
          "api/" +
            id +
            "/" +
            file +
            (anchor ? "#" + encodeURIComponent(anchor) : ""),
        );
      };
      for (const type of pkg.types ?? []) {
        const file = prefix + type.name + ".html";
        register(type.id, file);
        register([pkg.name, type.name].filter(Boolean).join("."), file);
        for (const member of type.members ?? [])
          register(member.id, file, member.anchor);
      }
      for (const item of [
        ...(pkg.functions ?? []),
        ...(pkg.properties ?? []),
        ...(pkg.typeAliases ?? []),
      ])
        register(item.id, prefix + "index.html", item.anchor ?? item.name);
    }
  }
  const mapping = path.join(work, "targets.tsv");
  fs.writeFileSync(
    mapping,
    [...targets].map((pair) => pair.join("\t")).join("\n"),
  );
  for (const [id, suite] of Object.entries(version.suites)) {
    segment(id);
    if (Object.hasOwn(version.modules, id))
      throw new Error("Suite and module share an ID: " + id);
    const src = fs.realpathSync(
      path.resolve(path.dirname(manifest), suite.directory),
    );
    const temp = fs.mkdtempSync(path.join(work, "suite-"));
    const input = path.join(temp, "input"),
      dir = path.join(temp, "site");
    fs.mkdirSync(input);
    scan(src, (file) => {
      if (
        !file.endsWith(".md") ||
        (!version.includeDrafts && /(^|\/)drafts(\/|$)/.test(file))
      )
        return;
      const dest = path.join(input, file);
      fs.mkdirSync(path.dirname(dest), { recursive: true });
      fs.copyFileSync(path.join(src, file), dest);
    });
    execFileSync(
      process.env.APIDOCS_JAVA || "java",
      [
        "-cp",
        process.env.APIDOCS_CLASSPATH,
        "dev.elide.apidocs.doclet.GuideSuite",
        suite.title || id,
        version.id,
        input,
        dir,
        mapping,
      ],
      { stdio: "inherit" },
    );
    const files = new Set();
    scan(dir, (file) => files.add(file));
    const model = json(path.join(dir, "api.json"));
    version.modules[id] = { dir, files, model, suite: true };
    function collect(node, label, page) {
      if (!node || typeof node !== "object") return;
      const key = node.target?.id;
      if (targets.has(key)) {
        const target = targets.get(key).split("#")[0];
        if (!backlinks.has(target)) backlinks.set(target, new Map());
        backlinks.get(target).set("guides/" + id + "/" + page, label);
      }
      for (const child of Object.values(node)) collect(child, label, page);
    }
    collect(model.module.doc, model.module.name, "index.html");
    for (const guide of model.module.guides ?? [])
      collect(guide, guide.title, "guides/" + guide.slug + ".html");
  }
  return backlinks;
}

const sitePath = (module, id) => (module.suite ? "guides/" : "api/") + id + "/";

function build(manifest, output) {
  const spec = json(manifest);
  const ids = new Set();
  for (const version of spec.versions) {
    segment(version.id);
    if (
      ids.has(version.id) ||
      ["latest", "index.html", "versions.json"].includes(version.id)
    )
      throw new Error("Reserved or duplicate version: " + version.id);
    ids.add(version.id);
    if (!Object.keys(version.modules).length)
      throw new Error("No modules for " + version.id);
    for (const [id, source] of Object.entries(version.modules)) {
      segment(id);
      const dir = fs.realpathSync(path.resolve(path.dirname(manifest), source));
      const model = json(path.join(dir, "api.json"));
      if (model.schema !== "apidocs/1")
        throw new Error("Expected apidocs/1 in " + dir);
      const files = [];
      scan(dir, (name) => files.push(name));
      if (!files.includes("index.html"))
        throw new Error("Missing rendered index in " + dir);
      version.modules[id] = { dir, model, files: new Set(files) };
    }
  }
  if (!ids.has(spec.latest))
    throw new Error("latest must name a configured version");
  if (fs.existsSync(output))
    throw new Error("Choose a new output directory: " + output);
  fs.mkdirSync(path.dirname(output), { recursive: true });
  const staging = fs.mkdtempSync(output + ".tmp-");
  const temp = fs.mkdtempSync(path.join(os.tmpdir(), "catalog-guides-"));
  try {
    const relations = new Map(
      spec.versions.map((v) => [v, guideSuites(v, manifest, temp)]),
    );
    const write = (name, data) => {
      const file = path.join(staging, name);
      fs.mkdirSync(path.dirname(file), { recursive: true });
      fs.writeFileSync(file, data);
    };
    const versionLinks = spec.versions.map((v) =>
      link(v.id + "/index.html", v.id),
    );
    write(
      "index.html",
      catalogPage(
        spec.versions.find((v) => v.id === spec.latest),
        "latest/",
        spec.title ?? "API reference",
        list([link("latest/index.html", "Latest · " + spec.latest), ...versionLinks], true),
      ),
    );
    write(
      "versions.json",
      JSON.stringify({
        latest: spec.latest,
        versions: spec.versions.map((v) => ({
          id: v.id,
          modules: Object.keys(v.modules).filter((id) => !v.modules[id].suite),
          suites: Object.keys(v.suites ?? {}),
        })),
      }),
    );
    for (const [index, v] of spec.versions.entries()) {
      const backlinks = relations.get(v);
      const moduleLinks = [],
        search = [];
      for (const [id, m] of Object.entries(v.modules)) {
        const prefix = sitePath(m, id);
        const base = v.id + "/" + prefix;
        moduleLinks.push(link(prefix + "index.html", m.model.module.name));
        const script = read(path.join(m.dir, "assets/search-index.js")).trim();
        const match = /^window\.apidocsSearch\s*=\s*([\s\S]*?);?$/.exec(script);
        if (!match) throw new Error("Unknown search index format: " + m.dir);
        for (const [label, kind, href, owner, summary, ...details] of JSON.parse(
          match[1],
        )) {
          if (!m.files.has(href.split("#")[0])) continue;
          search.push([label, kind, prefix + href, id, owner, summary, ...details]);
        }
        for (const file of m.files) {
          const src = path.join(m.dir, file);
          const owner = prefix + file.replace(/\.md$/, ".html");
          const related = [...(backlinks.get(owner) ?? [])].map(
            ([dest, label]) => [
              path.posix.relative(path.posix.dirname(owner), dest),
              label,
            ],
          );
          if (file.endsWith(".md") && related.length) {
            write(
              base + file,
              read(src) +
                "\n## Related guides\n\n" +
                related
                  .map(
                    ([href, label]) =>
                      "- [" +
                      label.replace(/[\[\]]/g, "\\$&") +
                      "](" +
                      href.replace(/\.html$/, ".md") +
                      ")",
                  )
                  .join("\n") +
                "\n",
            );
            continue;
          }
          if (!file.endsWith(".html")) {
            write(base + file, fs.readFileSync(src));
            continue;
          }
          const root = "../".repeat(3 + file.split("/").length - 1);
          const versions = spec.versions.map((other) => {
            const target = other.modules[id];
            const dest = target
              ? sitePath(target, id) +
                (target.files.has(file) ? file : "index.html")
              : "index.html";
            return link(root + other.id + "/" + dest, other.id);
          });
          const modules = Object.keys(v.modules).map((other) =>
            link(
              root +
                v.id +
                "/" +
                sitePath(v.modules[other], other) +
                "index.html",
              other,
            ),
          );
          const menu =
            '<details class="catalog-menu"><summary>Versions and modules</summary><nav aria-label="Reference catalog"><p>Versions · ' +
            versions.join(" · ") +
            "</p><p>Modules · " +
            modules.join(" · ") +
            "</p>" +
            link(root + v.id + "/index.html", "Search all modules") +
            "</nav></details>";
          write(
            base + file,
            read(src)
              .replace(
                /<a class=(?:"brand"|brand) /,
                () =>
                  '<a class="brand" aria-label="' +
                  escape(m.model.module.name + " overview") +
                  '" ',
              )
              .replace(
                "</main>",
                () =>
                  (related.length
                    ? "<section><h2>Related guides</h2>" +
                      list(related.map(([href, label]) => link(href, label))) +
                      "</section>"
                    : "") + "</main>",
              )
              .replace("</header>", () => menu + "</header>"),
          );
        }
      }
      // Every page uses its module's index. Keep local entries first and append the version's other sites.
      for (const [id, m] of Object.entries(v.modules)) {
        const prefix = sitePath(m, id);
        const ranked = [
          ...search.filter((row) => row[3] === id),
          ...search.filter((row) => row[3] !== id),
        ];
        const entries = ranked.map(
          ([label, kind, href, module, owner, summary, ...details]) => [
            label,
            kind,
            path.posix.relative(prefix, href),
            module === id ? owner : module + " · " + owner,
            summary,
            ...details,
          ],
        );
        write(
          v.id + "/" + prefix + "assets/search-index.js",
          "window.apidocsSearch=" + JSON.stringify(entries) + ";",
        );
      }
      const comparisons = [];
      for (const previous of spec.versions.slice(index + 1)) {
        const name = "changes/" + previous.id + ".html";
        comparisons.push(link(name, "Changes since " + previous.id));
        write(
          v.id + "/" + name,
          catalogPage(
            v,
            "../",
            v.id + " compared with " + previous.id,
            link("../index.html", "Module index") + changes(previous, v),
          ),
        );
      }
      write(
        v.id + "/search.js",
        "const catalogSearch=" + JSON.stringify(search) + ";\n" + catalogClient,
      );
      write(
        v.id + "/index.html",
        catalogPage(
          v,
          "",
          v.id,
          link("../index.html", "All versions") +
            list(moduleLinks, true) +
            '<eld-docs-catalog-search label="Search all modules" placeholder="Search all modules (/)" empty="No matches" shortcut></eld-docs-catalog-search>' +
            comparisons.join(" · ") +
            '<script src="search.js"></script>',
        ),
      );
    }
    fs.cpSync(path.join(staging, spec.latest), path.join(staging, "latest"), {
      recursive: true,
    });
    fs.renameSync(staging, output);
  } finally {
    fs.rmSync(temp, { recursive: true, force: true });
    fs.rmSync(staging, { recursive: true, force: true });
  }
}

function serve(directory, port) {
  const root = fs.realpathSync(directory);
  const mime = {
    ".md": "text/markdown",
    ".html": "text/html",
    ".js": "application/javascript",
    ".css": "text/css",
    ".json": "application/json",
    ".ndjson": "application/x-ndjson",
    ".svg": "image/svg+xml",
    ".png": "image/png",
    ".woff2": "font/woff2",
    ".txt": "text/plain",
    ".xml": "application/xml",
  };
  const server = http.createServer((req, res) => {
    if (!["GET", "HEAD"].includes(req.method)) {
      res.writeHead(405, { allow: "GET, HEAD" }).end();
      return;
    }
    try {
      const url = new URL(req.url, "http://localhost");
      let file = fs.realpathSync(
        path.join(root, decodeURIComponent(url.pathname)),
      );
      if (file !== root && !file.startsWith(root + path.sep)) throw new Error();
      if (fs.statSync(file).isDirectory()) {
        if (!url.pathname.endsWith("/")) {
          res
            .writeHead(308, {
              location: url.pathname.replace(/^\/+/, "/") + "/" + url.search,
            })
            .end();
          return;
        }
        file = fs.realpathSync(path.join(file, "index.html"));
      }
      if (!file.startsWith(root + path.sep)) throw new Error();
      if (file.endsWith(".html")) {
        res.setHeader("Vary", "Accept");
        const types = (req.headers.accept ?? "").split(",").map((part) => {
          const [type, ...params] = part.trim().toLowerCase().split(";");
          const q = params.map((x) => x.trim()).find((x) => x.startsWith("q="));
          return [type, q ? Number(q.slice(2)) : 1];
        });
        const quality = (t) => {
          for (const range of [t, "text/*", "*/*"]) {
            const match = types.find(([type]) => type.trim() === range);
            if (match) return match[1];
          }
          return 0;
        };
        const md = file.slice(0, -5) + ".md";
        if (
          (quality("text/markdown") ?? 0) > 0 &&
          quality("text/markdown") > (quality("text/html") ?? 0) &&
          fs.existsSync(md)
        )
          file = fs.realpathSync(md);
      }
      if (!file.startsWith(root + path.sep) || !fs.statSync(file).isFile())
        throw new Error();
      res.setHeader(
        "Content-Type",
        mime[path.extname(file)] ?? "application/octet-stream",
      );
      if (req.method === "HEAD") res.end();
      else
        fs.createReadStream(file)
          .on("error", () => res.destroy())
          .pipe(res);
    } catch {
      res.writeHead(404).end();
    }
  });
  server.listen(Number(port ?? 8080), "127.0.0.1", () =>
    console.log(
      "Serving " + root + " on http://127.0.0.1:" + server.address().port,
    ),
  );
}

const [command, a, b] = process.argv.slice(2);
if (command === "build" && a && b) build(path.resolve(a), path.resolve(b));
else if (command === "serve" && a) serve(a, b);
else
  throw new Error(
    "Usage: catalog.mjs build manifest.json new-directory | serve directory [port]",
  );
