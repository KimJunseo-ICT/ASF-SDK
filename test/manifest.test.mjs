import test from 'node:test';
import assert from 'node:assert/strict';
import {readFileSync} from 'node:fs';
import {validateManifest,resolveFootprint,fits} from '../src/manifest.mjs';
const sample=()=>JSON.parse(readFileSync(new URL('../examples/manifest.json',import.meta.url),'utf8'));
test('example manifest is valid',()=>assert.deepEqual(validateManifest(sample()),[]));
test('invalid dimensions and duplicate IDs are rejected',()=>{
  const m=sample();m.items[0].footprint.width=0;m.items.push(m.items[0]);
  assert.equal(validateManifest(m).length,3);
});
test('invalid namespace, unknown keys and invalid state are rejected',()=>{
  const m=sample();m.items[0].id='bread';m.items[0].typo=true;m.items[1].states['Bad State']={width:1,height:1};
  assert.equal(validateManifest(m).length,3);
});
test('state and rotation resolve deterministic footprints',()=>{
  const item=sample().items[1];
  assert.deepEqual(resolveFootprint(item,{state:'packed'}),{width:2,height:2});
  assert.deepEqual(resolveFootprint(item,{state:'unknown',rotated:true}),{width:3,height:2});
  assert.throws(()=>resolveFootprint(sample().items[0],{rotated:true}));
});
test('placement refuses blocked, out-of-bounds and malformed grids',()=>{
  const grid=[[false,false,false],[false,true,false],[false,false,false]];
  assert.equal(fits(grid,0,0,{width:1,height:2}),true);
  assert.equal(fits(grid,0,0,{width:2,height:2}),false);
  assert.equal(fits(grid,2,2,{width:1,height:2}),false);
  assert.equal(fits([[false],[]],0,0,{width:1,height:1}),false);
});