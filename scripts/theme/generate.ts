import { writeFileSync } from 'node:fs';
import { colorKt, colorKtPath } from './scheme.ts';

writeFileSync(colorKtPath, colorKt());
