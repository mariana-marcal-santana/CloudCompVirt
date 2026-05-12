#!/bin/bash

# Script para executar muitos pedidos com complexidade progressiva
# Fractals: 50, Gray-Scott: 20, DNA: 50

echo "=== Pedidos progressivos: Fractals (50) ==="
for i in {1..50}; do
    # Aumenta width, height e iterations linearmente
    width=$((20 + i * 6))      # 26 -> 320
    height=$((20 + i * 6))
    iterations=$((5 + i * 2))  # 7 -> 105
    echo "Pedido $i/50: fractals?w=$width&h=$height&iterations=$iterations"
    curl -s "http://localhost:8000/fractals?w=$width&h=$height&iterations=$iterations" > /dev/null
    sleep 0.2
done

echo "=== Pedidos progressivos: Gray-Scott (20) ==="
for i in {1..20}; do
    # Aumenta size e maxIterations
    size=$((20 + i * 12))        # 32 -> 248
    maxIter=$((500 + i * 500))   # 1000 -> 10500
    echo "Pedido $i/20: grayscott?size=$size&maxIterations=$maxIter&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe"
    curl -s "http://localhost:8000/grayscott?size=$size&maxIterations=$maxIter&f=0.030&k=0.062&stopOnExtinction=false&seedMode=stripe" > /dev/null
    sleep 0.5
done

echo "=== Pedidos progressivos: DNA (50) ==="
# Função auxiliar para gerar sequência repetida
repeat() {
    local s="$1"
    local n="$2"
    local result=""
    for ((j=0; j<n; j++)); do
        result="${result}${s}"
    done
    printf "%s" "$result"
}

for i in {1..50}; do
    # Aumenta comprimento da sequência e minLength
    len=$((10 + i * 4))          # 14 -> 210
    minLen=$((2 + i / 5))        # 2 -> 12 (crescimento mais lento)
    # Gerar sequências alternando "AT" e "CG" para variedade
    if (( i % 2 == 0 )); then
        pattern="AT"
    else
        pattern="CG"
    fi
    seq1=$(repeat "$pattern" $((len / 2)))
    seq2=$(repeat "$pattern" $((len / 2)))
    echo "Pedido $i/50: dna?seq1=$seq1&seq2=$seq2&minLength=$minLen&stopOnFirst=False"
    curl -s "http://localhost:8000/dna?seq1=$seq1&seq2=$seq2&minLength=$minLen&stopOnFirst=False" > /dev/null
    sleep 0.2
done

echo "=== Todos os pedidos concluídos ==="
echo "Verifique o ficheiro complexity/complexities.csv para as métricas."