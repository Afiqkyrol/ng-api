# Arts simulation (v0.5 stats)

300 fights a matchup, planner beam 6, 5 s. Win rates count a draw as half. Corpse's coffin starts 100% full. Guard: hits x0.75.

## Power: average win rate against the other four (thunder, spear, corpse, brute, mage)

| Level | Thunder | Spear | Corpse | Brute | Mage |
|---|---|---|---|---|---|
| 55 | 74% | 71% | 78% | 10% | 16% |

### Duels at Lv 55 (row's win rate · average rounds)

| | Thunder | Spear | Corpse | Brute | Mage |
|---|---|---|---|---|---|
| **Thunder** | 52% · 13.7 | 50% · 4.2 | 51% · 6.6 | 96% · 4.5 | 100% · 6.4 |
| **Spear** | 50% · 4.2 | 51% · 5.6 | 37% · 5.4 | 100% · 4.1 | 96% · 3.2 |
| **Corpse** | 49% · 6.6 | 63% · 5.4 | 49% · 18.5 | 100% · 4.9 | 100% · 4.6 |
| **Brute** | 4% · 4.5 | 0% · 4.1 | 0% · 4.9 | 49% · 6.6 | 38% · 4.6 |
| **Mage** | 0% · 6.4 | 4% · 3.2 | 0% · 4.6 | 62% · 4.6 | 53% · 6.1 |

## Against a group (3 enemies 5 layers lower: two Bandits, a Rogue Mage) and a boss (a peer Brute with ×2.0 HP)

| Level | Art | Group: win · rounds · HP left | Boss: win · rounds · HP left |
|---|---|---|---|
| 55 | Thunder | 100% · 4.2 · 90% | 49% · 7.2 · 23% |
| 55 | Spear | 100% · 5.0 · 96% | 96% · 6.3 · 50% |
| 55 | Corpse | 100% · 4.2 · 99% | 42% · 10.0 · 28% |

## What the planner used (uses per fight · share of the art's damage)

### Thunder

| Level | Skills |
|---|---|
| 55 | spark 6.7 · 27%; step 1.9 · 7%; bolt 1.7 · 26%; arc 1.4 · 11%; judgment 1.2 · 25%; ride 1.0 · 0%; barrier 0.8 · 0%; guard 0.6 · 0%; domain 0.5 · 5%; |

### Spear

| Level | Skills |
|---|---|
| 55 | thrust 6.9 · 49%; piercer 1.0 · 24%; guard 1.0 · 0%; sweep 0.7 · 10%; vault 0.6 · 0%; heaven 0.5 · 14%; dash 0.5 · 1%; wall 0.4 · 0%; intent 0.3 · 1%; |

### Corpse

| Level | Skills |
|---|---|
| 55 | palm 17.7 · 47%; rend 4.0 · 36%; grasp 3.8 · 8%; guard 1.4 · 0%; swap 0.7 · 0%; explode 0.4 · 7%; raise 0.3 · 1%; transfer 0.2 · 0%; devour 0.1 · 0%; sea 0.1 · 1%; |

### Brute

| Level | Skills |
|---|---|
| 55 | strike 7.2 · 45%; heavy 1.8 · 25%; crush 1.4 · 29%; guard 1.0 · 0%; |

### Mage

| Level | Skills |
|---|---|
| 55 | strike 6.2 · 45%; heavy 1.5 · 24%; crush 1.3 · 31%; guard 0.9 · 0%; |

## Sample fights (first lines of the log)

### Thunder vs Spear, Lv 35 (winner: side 0, 5 rounds)

```
R1 Thunder uses Storm Ride
R1 Thunder uses Spark on Spear
R1 Thunder hits Spear for 1323
R1 Spear is Paralyzed
R1 Thunder uses Spark on Spear
R1 Thunder hits Spear for 1323
R1 Spear uses Guard
R2 Thunder uses Spark on Spear
R2 Thunder hits Spear for 993
R2 Thunder uses Lightning Bolt on Spear
R2 Thunder hits Spear for 3772
R2 Spear uses Spear Dash on Thunder
R2 Spear hits Thunder for 953
R2 Spear uses Thrust on Thunder
R2 Spear hits Thunder for 1310
R2 Spear uses Thrust on Thunder
R2 Spear hits Thunder for 2083 (crit)
R2 Spear uses Thrust on Thunder
R2 Spear hits Thunder for 1489
R2 Spear hits Thunder for 1087 (crit)
R3 Spear uses Thrust on Thunder
R3 Spear hits Thunder for 1489
R3 Spear hits Thunder for 715
R3 Spear uses Dragon Piercer on Thunder
R3 Spear hits Thunder for 5419
R3 Spear hits Thunder for 238
R3 Thunder uses Thunder Step
R3 Thunder uses Spark on Spear
R3 Thunder hits Spear for 1323
R3 Thunder uses Spark on Spear
R3 Thunder hits Spear for 1323
R3 Thunder uses Spark on Spear
R3 Thunder hits Spear for 1323
R4 Spear hits Thunder for 238
R4 Thunder uses Arc on Spear
R4 Thunder hits Spear for 2117
R4 Thunder hits Spear for 529
R4 Thunder uses Spark on Spear
R4 Thunder hits Spear for 1323
R4 Thunder uses Guard
R4 Spear uses Guard
R4 Spear uses Thrust on Thunder
R4 Spear hits Thunder for 938
R4 Spear uses Thrust on Thunder
R4 Spear hits Thunder for 983
R4 Spear uses Thrust on Thunder
R4 Spear misses Thunder
R5 Spear hits Thunder for 238
R5 Thunder uses Spark on Spear
R5 Thunder hits Spear for 1510 (crit)
R5 Thunder uses Spark on Spear
R5 Thunder hits Spear for 1985
R5 Thunder uses Spark on Spear
R5 Thunder hits Spear for 1510 (crit), and Spear falls
```

### Corpse vs a group, Lv 25 (winner: side 0, 6 rounds)

```
R1 Corpse uses Corpse Explosion
R1 Corpse hits Bandit for 581
R1 Corpse hits Rogue Mage for 581
R1 Corpse hits Bandit II for 581
R1 Corpse uses Grasping Dead
R1 Corpse raises a puppet
R1 Corpse uses Grasping Dead
R1 Corpse raises a puppet
R1 Corpse's puppet hits Bandit for 194
R1 Corpse's puppet hits Bandit for 194
R1 Corpse hits Bandit II for 65
R1 Bandit II uses Crushing Blow on Corpse's puppet
R1 Bandit II hits Corpse's puppet for 401
R1 Bandit II uses Strike on Corpse's puppet
R1 Bandit II hits Corpse's puppet for 115
R1 Corpse hits Rogue Mage for 65
R1 Rogue Mage uses Heavy Blow on Corpse's puppet
R1 Rogue Mage hits Corpse's puppet for 252, and Corpse's puppet falls
R1 Rogue Mage uses Strike on Corpse's puppet
R1 Rogue Mage misses Corpse's puppet
R1 Rogue Mage uses Strike on Corpse's puppet
R1 Rogue Mage hits Corpse's puppet for 115
R1 Corpse hits Bandit for 65
R1 Bandit uses Crushing Blow on Corpse's puppet
R1 Bandit hits Corpse's puppet for 401, and Corpse's puppet falls
R1 Bandit uses Strike on Corpse
R1 Bandit hits Corpse for 115
R2 Corpse uses Puppet Rend on Bandit
R2 Corpse hits Bandit for 516
R2 Corpse uses Corpse Poison Palm on Bandit II
R2 Corpse hits Bandit II for 290
R2 Corpse uses Corpse Poison Palm on Rogue Mage
R2 Corpse hits Rogue Mage for 290
R2 Corpse hits Bandit for 65
R2 Bandit uses Guard
R2 Bandit uses Heavy Blow on Corpse
R2 Bandit hits Corpse for 252
R2 Bandit uses Strike on Corpse
R2 Bandit hits Corpse for 115
R2 Corpse hits Bandit II for 65
R2 Bandit II uses Guard
R2 Bandit II uses Heavy Blow on Corpse
R2 Bandit II hits Corpse for 252
R2 Bandit II uses Strike on Corpse
R2 Bandit II hits Corpse for 115
R2 Corpse hits Rogue Mage for 65
R2 Rogue Mage uses Crushing Blow on Corpse
R2 Rogue Mage hits Corpse for 401
R2 Rogue Mage uses Strike on Corpse
R2 Rogue Mage hits Corpse for 115
R3 Corpse uses Corpse Poison Palm on Bandit
R3 Corpse hits Bandit for 331 (crit)
R3 Corpse uses Corpse Poison Palm on Rogue Mage
R3 Corpse hits Rogue Mage for 290
R3 Corpse uses Corpse Poison Palm on Bandit II
R3 Corpse hits Bandit II for 218
R3 Corpse uses Corpse Poison Palm on Rogue Mage
R3 Corpse hits Rogue Mage for 290
R3 Corpse hits Bandit for 65
R3 Bandit uses Strike on Corpse
R3 Bandit misses Corpse
R3 Bandit uses Strike on Corpse
R3 Bandit hits Corpse for 175 (crit)
R3 Bandit uses Strike on Corpse
R3 Bandit hits Corpse for 115
R3 Bandit uses Strike on Corpse
R3 Bandit misses Corpse
R3 Corpse hits Rogue Mage for 65
R3 Rogue Mage uses Heavy Blow on Corpse
R3 Rogue Mage hits Corpse for 252
```

### Spear vs the boss, Lv 45 (winner: side 0, 8 rounds)

```
R1 Spear uses Pole Vault
R1 Spear uses Spear Dash on Boss
R1 Spear hits Boss for 3880
R1 Spear uses Thrust on Boss
R1 Spear hits Boss for 8114 (crit)
R1 Boss uses Guard
R2 Spear hits Boss for 5456
R2 Spear uses Spear Wall
R2 Spear uses Thrust on Boss
R2 Spear hits Boss for 4547
R2 Spear hits Boss for 2182
R2 Spear uses Thrust on Boss
R2 Spear hits Boss for 4547
R2 Spear hits Boss for 970
R2 Boss uses Guard
R2 Boss uses Crushing Blow on Spear
R2 Spear hits Boss for 2910
R2 Boss hits Spear for 8417
R3 Spear hits Boss for 970
R3 Boss uses Guard
R3 Boss uses Heavy Blow on Spear
R3 Spear hits Boss for 2910
R3 Boss hits Spear for 5290
R3 Boss uses Strike on Spear
R3 Spear hits Boss for 2910
R3 Boss hits Spear for 2405
R3 Spear uses Thrust on Boss
R3 Spear hits Boss for 4547
R3 Spear hits Boss for 2182
R3 Spear uses Thrust on Boss
R3 Spear hits Boss for 4547
R3 Spear uses Thrust on Boss
R3 Spear hits Boss for 4547
R3 Spear uses Thrust on Boss
R3 Spear hits Boss for 4547
R4 Spear hits Boss for 970
R4 Boss uses Guard
R4 Boss uses Strike on Spear
R4 Spear hits Boss for 2910
R4 Boss hits Spear for 2405
R4 Boss uses Strike on Spear
R4 Spear hits Boss for 4426 (crit)
R4 Boss hits Spear for 2405
R4 Boss uses Strike on Spear
R4 Spear hits Boss for 2910
R4 Boss hits Spear for 2405
R4 Spear uses Sweeping Spear on Boss
R4 Spear hits Boss for 7275
R4 Spear uses Thrust on Boss
R4 Spear hits Boss for 4547
R4 Spear hits Boss for 3319 (crit)
R4 Spear uses Guard
R5 Spear hits Boss for 970
R5 Boss uses Heavy Blow on Spear
R5 Boss hits Spear for 7558
R5 Boss uses Strike on Spear
R5 Boss hits Spear for 5225 (crit)
R5 Boss uses Strike on Spear
R5 Boss hits Spear for 3435
R5 Spear uses Thrust on Boss
R5 Spear hits Boss for 6062
R5 Spear hits Boss for 2910
R5 Spear uses Thrust on Boss
R5 Spear hits Boss for 6062
R5 Spear uses Thrust on Boss
R5 Spear hits Boss for 6062
R5 Spear uses Thrust on Boss
R5 Spear hits Boss for 6062
R6 Spear hits Boss for 970
R6 Boss uses Crushing Blow on Spear
```
