import {readFile} from 'node:fs/promises';
import {validateManifest} from './manifest.mjs';

const files=process.argv.slice(2);
if (!files.length) {
  console.error('Usage: node src/cli.mjs <manifest.json> [...]');
  process.exitCode=2;
} else {
  for(const file of files) {
    try {
      const data=JSON.parse((await readFile(file,'utf8')).replace(/^\uFEFF/,''));
      const errors=validateManifest(data);
      if(errors.length) {
        console.error(file+': invalid');
        for(const {path,message} of errors) console.error('  '+path+': '+message);
        process.exitCode=1;
      } else console.log(file+': valid ('+data.items.length+' items)');
    } catch(error) {
      console.error(file+': '+error.message);
      process.exitCode=1;
    }
  }
}