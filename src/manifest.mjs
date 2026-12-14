const ID = /^[a-z0-9_.-]+:[a-z0-9_./-]+$/;
const LABEL = /^[a-z0-9_.-]+$/;
const object = v => v !== null && typeof v === 'object' && !Array.isArray(v);
const text = v => typeof v === 'string' && v.trim().length > 0;
const size = v => Number.isInteger(v) && v >= 1 && v <= 64;

export function validateManifest(manifest) {
  const errors = [];
  const check = (condition, path, message) => { if (!condition) errors.push({path, message}); };
  const keys = (value, allowed, path) => {
    for (const k of Object.keys(value)) check(allowed.includes(k), path+'.'+k, 'Unknown field');
  };
  const footprint = (value, path) => {
    if (!object(value)) { check(false,path,'Expected a footprint object'); return; }
    keys(value,['width','height'],path);
    check(size(value.width),path+'.width','Expected an integer from 1 to 64');
    check(size(value.height),path+'.height','Expected an integer from 1 to 64');
  };
  if (!object(manifest)) return [{path:'$',message:'Expected an object'}];
  keys(manifest,['schemaVersion','id','name','items'],'$');
  check(manifest.schemaVersion === 1,'$.schemaVersion','Expected schema version 1');
  check(typeof manifest.id === 'string' && ID.test(manifest.id),'$.id','Expected a namespaced identifier');
  check(text(manifest.name),'$.name','Expected a non-empty name');
  if (!Array.isArray(manifest.items)) { check(false,'$.items','Expected an array'); return errors; }
  const ids = new Set();
  manifest.items.forEach((item,i) => {
    const p = '$.items['+i+']';
    if (!object(item)) {check(false,p,'Expected an item object');return;}
    keys(item,['id','footprint','rotatable','states'],p);
    check(typeof item.id === 'string' && ID.test(item.id),p+'.id','Expected a namespaced identifier');
    check(!ids.has(item.id),p+'.id','Duplicate item identifier');
    ids.add(item.id);
    footprint(item.footprint,p+'.footprint');
    check(typeof item.rotatable === 'boolean',p+'.rotatable','Expected boolean');
    if (item.states !== undefined) {
      if (!object(item.states)) {check(false,p+'.states','Expected an object');return;}
      for (const [state,value] of Object.entries(item.states)) {
        check(LABEL.test(state),p+'.states.'+state,'Invalid state label');
        footprint(value,p+'.states.'+state);
      }
    }
  });
  return errors;
}

export function resolveFootprint(item, {state, rotated = false} = {}) {
  if (!object(item) || !object(item.footprint)) throw new TypeError('Invalid item');
  if (rotated && !item.rotatable) throw new Error('Item cannot be rotated');
  const f = state !== undefined && item.states && Object.hasOwn(item.states,state)
    ? item.states[state] : item.footprint;
  if (!size(f.width) || !size(f.height)) throw new TypeError('Invalid footprint');
  return rotated ? {width:f.height,height:f.width} : {width:f.width,height:f.height};
}

export function fits(grid, x, y, footprint) {
  if (!Array.isArray(grid) || grid.length === 0 || !Array.isArray(grid[0]) || grid[0].length === 0) return false;
  const rows=grid.length, columns=grid[0].length;
  if (grid.some(row => !Array.isArray(row) || row.length !== columns || row.some(cell=>typeof cell!=='boolean'))) return false;
  if (!Number.isInteger(x)||!Number.isInteger(y)||x<0||y<0||!object(footprint)||!size(footprint.width)||!size(footprint.height)) return false;
  if (x+footprint.width>columns||y+footprint.height>rows) return false;
  for(let r=y;r<y+footprint.height;r++) for(let c=x;c<x+footprint.width;c++) if(grid[r][c]) return false;
  return true;
}