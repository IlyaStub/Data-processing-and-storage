(ns task-с1.core)

(defn str-no-equal [alphabet n]
  (let [alphabet (vec alphabet)]
    (if (zero? n)
      [""]
      (reduce
        (fn [acc _]
          (mapcat
            (fn [s]
              (->> alphabet
                   (remove #(= (str %) (subs s (dec (count s)) (count s))))
                   (map #(str s %)))
            ) ;; берем все символы алфавита кроме s (последней буквы в списке) и добавляем к строкам
            acc
          ) ;; применяем fn [s] ко всем словам в acc и объединяем в acc
        ) ;; функция: берёт текущий acc (список строк) и возвращает новый список строк, каждая из которых на 1 длиннее.
        alphabet
        (range (dec n))
      ) ;; если n != 0, то ответ - список полученный циклом из n-1 операции добавлением букв к концу слов
    ) ;; если n = 0, то ответ - пустой список
  )
)