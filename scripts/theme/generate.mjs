import { writeFileSync } from 'node:fs';
import { colorKt, colorKtPath } from './scheme.mjs';

writeFileSync(colorKtPath, colorKt());
