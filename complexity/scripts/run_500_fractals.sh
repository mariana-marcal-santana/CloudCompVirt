#!/bin/bash

# Script para 500 pedidos fractals com complexidade progressiva
# Parâmetros: width, height (quadrados), iterations
# Fórmulas:
#   lado = 10 + (i/500)^1.8 * 990   (de 10 a ~1000)
#   iters = 5 + (i/500)^1.2 * 495    (de 5 a 500)

total=500
echo "=== Gerando $total pedidos fractals progressivos ==="

for i in $(seq 1 $total); do
    # Progresso normalizado entre 0 e 1
    p=$(echo "scale=4; $i / $total" | bc -l)
    
    # Cálculo do lado (width = height) usando potência: p^1.8
    lado_raw=$(echo "scale=0; 10 + ($p ^ 1.8) * 990" | bc -l 2>/dev/null)
    # Fallback se bc não suportar potência (usar awk)
    if [ -z "$lado_raw" ]; then
        lado_raw=$(awk -v p="$p" 'BEGIN {printf "%.0f", 10 + (p^1.8)*990}')
    fi
    lado=${lado_raw%.*}  # truncar para inteiro
    
    # Cálculo das iterações: p^1.2
    iters_raw=$(echo "scale=0; 5 + ($p ^ 1.2) * 495" | bc -l 2>/dev/null)
    if [ -z "$iters_raw" ]; then
        iters_raw=$(awk -v p="$p" 'BEGIN {printf "%.0f", 5 + (p^1.2)*495}')
    fi
    iters=${iters_raw%.*}
    
    # Garantir mínimo 1
    [ $lado -lt 1 ] && lado=1
    [ $iters -lt 1 ] && iters=1
    
    # Envia pedido (silenciosamente)
    curl -s "http://localhost:8000/fractals?w=$lado&h=$lado&iterations=$iters" > /dev/null
    
    # Mostra progresso a cada 50 pedidos
    if [ $((i % 50)) -eq 0 ]; then
        echo "Progresso: $i / $total (lado=$lado, iters=$iters)"
    fi
    
    # Pequena pausa para não sobrecarregar
    sleep 0.05
done

echo "=== Concluído! Verifique complexity/complexities.csv ==="