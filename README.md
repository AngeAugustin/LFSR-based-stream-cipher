# LFSR-Based Stream Cipher

Une implémentation Java propre et extensible d’un **chiffrement par flot synchrone** utilisant un registre à décalage à rétroaction linéaire (**LFSR 16 bits**) comme générateur de clé (keystream).

---

## Vue d’ensemble du projet

Objectif : montrer comment construire un **chiffrement par flot** simple en Java, basé sur un LFSR, dans un style propre (SOLID, séparation des responsabilités, pas de bibliothèques externes).

- Le LFSR génère une **suite de bits pseudo-aléatoires** (keystream) à partir d’une **graine** (seed) de 16 bits.
- Pour chiffrer, on fait un **XOR** entre chaque octet du message et chaque octet du keystream.
- Pour déchiffrer, on refait exactement le même keystream (même graine, même algorithme) et on refait un XOR : on récupère le message d’origine.

---

## Structure du projet

```
src/
├── generator/
│   ├── StreamGenerator.java   # Interface pour générateurs de flot interchangeables
│   └── LFSR16.java            # LFSR 16 bits (polynôme x^16 + x^14 + x^13 + x^11 + 1)
├── cipher/
│   └── StreamCipher.java      # Chiffrement/déchiffrement par XOR avec un StreamGenerator
└── Main.java                  # Démonstration + pseudo-tests unitaires
```

---

## Détails de conception (Design)

### 1. Interface `StreamGenerator`

Fichier : `src/generator/StreamGenerator.java`

Cette interface définit le contrat minimal pour tout générateur de flot de bits utilisé par un chiffrement par flot :

- **`int nextBit()`** : renvoie le prochain bit (0 ou 1) et avance l’état interne.
- **`int nextByte()`** : renvoie le prochain octet (0–255) en concaténant 8 bits successifs.
- **`void reset()`** : remet le générateur dans son état initial (la graine), pour régénérer le même flot.
- **`byte[] generateKeystream(int lengthInBytes)`** : génère un tableau d’octets de keystream de longueur donnée.

Grâce à cette abstraction, on peut remplacer facilement `LFSR16` par un autre générateur de flot sans changer `StreamCipher`.

---

### 2. `LFSR16` : générateur LFSR 16 bits

Fichier : `src/generator/LFSR16.java`

#### 2.1. État interne et paramètres

- L’état est un **registre de 16 bits** stocké dans un `int` (on ne garde que les 16 bits de poids faible).
- Constantes :
  - `REGISTER_BITS = 16`
  - `MASK_16 = 0xFFFF` (masque pour garder seulement 16 bits)
  - Taps (positions de rétroaction) : `TAP_16 = 16`, `TAP_14 = 14`, `TAP_13 = 13`, `TAP_11 = 11`
- La graine (`seed`) est passée au constructeur, masquée avec `MASK_16`.  
  **Si la graine vaut 0**, une `IllegalArgumentException` est levée, car l’état tout zéro est un point fixe (le LFSR resterait bloqué à 0).
- On mémorise aussi `initialSeed` pour que `reset()` puisse restaurer l’état initial.

#### 2.2. Polynôme de rétroaction et mathématiques

Le LFSR implémente le polynôme de rétroaction :

\[
x^{16} + x^{14} + x^{13} + x^{11} + 1
\]

On numérote les bits de 1 (LSB) à 16 (MSB).  
La **nouvelle valeur du bit de poids fort** (MSB) à chaque pas est :

\[
f = b_{16} \oplus b_{14} \oplus b_{13} \oplus b_{11}
\]

où \(b_i\) est le bit à la position \(i\).

**Un pas d’LFSR (step)** se déroule comme suit :

1. Lire le bit de sortie = bit de poids faible actuel (LSB).
2. Calculer le bit de rétroaction \(f\) via le XOR des taps.
3. Décaler le registre d’un bit vers la droite.
4. Insérer \(f\) comme nouveau bit de poids fort (MSB).

En pseudo-code :

```java
int outputBit = register & 1;                  // ancien LSB
int f = feedback();                            // XOR des taps 16, 14, 13, 11
register = ((register >> 1) | (f << 15)) & 0xFFFF;
return outputBit;
```

#### 2.3. Méthodes principales

- **`nextBit()`** : délègue à `step()` et renvoie le bit produit (0 ou 1).
- **`nextByte()`** :
  - Appelle 8 fois `step()` et construit un octet en positionnant chaque bit en partant du LSB.
  - Renvoie un entier dans la plage 0–255.
- **`reset()`** : remet `register = initialSeed;` pour que le flot de bits recommence à l’identique.
- **`generateKeystream(int lengthInBytes)`** : alloue un tableau de taille `lengthInBytes` et remplit chaque élément via `nextByte()`.

Ainsi, pour une graine donnée, la séquence de bits/octets produite est **entièrement déterministe et reproductible**.

---

### 3. `StreamCipher` : chiffrement par flot synchrone

Fichier : `src/cipher/StreamCipher.java`

Cette classe implémente un chiffrement par flot **synchrone** en se basant sur un `StreamGenerator` injecté au constructeur.

- Le constructeur prend un `StreamGenerator` (par exemple un `LFSR16`) :
  - Vérifie qu’il n’est pas `null`.
  - Le stockage se fait dans un champ final pour garantir l’injection unique de la dépendance.

- **Principe de chiffrement / déchiffrement** :
  - Pour chaque octet d’entrée (`data[i]`), on récupère un octet de keystream (`generator.nextByte()`).
  - On calcule `(data[i] & 0xFF) ^ keyByte` pour faire un XOR correct sur 8 bits.
  - On stocke le résultat dans le tableau de sortie.

- **`encrypt(byte[] plaintext)`** :
  - Vérifie que `plaintext` n’est pas `null`.
  - Retourne le résultat de `xorWithKeystream(plaintext)`.

- **`decrypt(byte[] ciphertext)`** :
  - Même logique que `encrypt`, car XOR est symétrique (P XOR K XOR K = P).
  - **Important** : pour que le déchiffrement fonctionne, le générateur doit être remis dans **exactement le même état** qu’au début du chiffrement (même graine + `reset()`).

Cette conception respecte le principe d’**inversion de dépendance** : `StreamCipher` ne dépend que de l’interface `StreamGenerator`, pas d’une implémentation concrète.

---

### 4. `Main` : démonstration et tests “style unitaires”

Fichier : `src/Main.java`

Cette classe montre comment utiliser les composants et effectue des vérifications simples du comportement.

#### 4.1. Démonstration de chiffrement/déchiffrement

- Définit une graine : `DEMO_SEED = 0xACE1;` (16 bits non nuls).
- Crée un `LFSR16` avec cette graine, puis un `StreamCipher` basé sur ce générateur.
- Message : `"Hello, LFSR!"`, converti en bytes UTF-8.
- Chiffre avec `cipher.encrypt(plaintext)`.
- Appelle `generator.reset();` pour remettre l’LFSR dans son état initial.
- Déchiffre avec `cipher.decrypt(ciphertext)`.
- Affiche :
  - le message original,
  - les octets chiffrés en hexadécimal,
  - le message déchiffré.
- Vérifie que `decrypted` == `plaintext` (égalité des tableaux de bytes).

Concrètement :

1. Pendant le chiffrement, `LFSR16` fournit un octet de keystream à chaque appel à `nextByte()`.
2. Chaque octet du message est XORé avec cet octet de keystream → ciphertext.
3. Pendant le déchiffrement, après `reset()`, l’LFSR régénère **exactement** le même keystream.
4. XOR du ciphertext avec ce même keystream redonne le plaintext.

#### 4.2. Tests style unitaires

`Main` exécute plusieurs vérifications :

- **Reproductibilité du keystream après `reset()`** :
  - Génère 16 octets de keystream, fait `reset()`, régénère 16 octets.
  - Les deux tableaux doivent être identiques.

- **Cohérence `nextByte()` vs 8 × `nextBit()`** :
  - Compare le résultat de `nextByte()` avec un octet reconstruit à partir de 8 appels consécutifs à `nextBit()`.

- **Validité de `generateKeystream()`** :
  - Vérifie que la longueur est correcte.
  - Vérifie qu’avec une graine non nulle, le keystream n’est pas composé uniquement de zéros.

- **Rejet de la graine zéro** :
  - Tente de créer `new LFSR16(0)` et attend une `IllegalArgumentException`.

- **Chiffrement d’un tableau vide** :
  - Vérifie que chiffrer un tableau de taille 0 renvoie un tableau de taille 0.

Chaque test affiche `[PASS]` ou `[FAIL]` et met à jour un compteur de tests.

---

## Compilation et exécution

Depuis la racine du projet (là où se trouve `src/`) :

```bash
# Compilation
javac -d out -sourcepath src src/generator/*.java src/cipher/*.java src/Main.java

# Exécution
java -cp out Main
```

Vous verrez le résultat de la démonstration (message original, chiffré, déchiffré) ainsi que les tests de cohérence pour l’LFSR et le chiffrement par flot.

---

## Usage pédagogique

Ce projet est adapté à un cours de cryptographie ou de sécurité :

- Le code est **court**, **structuré** et bien **documenté** (JavaDoc + commentaires).
- Il illustre :
  - les mathématiques d’un **LFSR** (polynôme, taps, rétroaction, décalage),
  - la notion de **keystream** et de chiffrement par flot synchrone,
  - des principes de conception objet (interfaces, injection de dépendance, séparation des responsabilités).
- Aucune bibliothèque externe n’est utilisée, uniquement le JDK standard.

