import {StatisticTime} from "./StatisticTime.js"
import {StatisticRegist} from "./StatisticRegist.js"

const TYPE_TIME = "time";
const TYPE_REGIST = "regist";

export class Statistic{
    constructor(type){
        this.type = type;
    }
    async formStatistic (date1, date2){
        switch(this.type){
              case TYPE_TIME: {
                var obj = new StatisticTime();
                console.log(obj.formStat(date1, date2));
                return obj.formStat(date1, date2);
              }
              case TYPE_REGIST: {
                var obj = new StatisticRegist();
                console.log(await obj.formStat(date1, date2));
                return await obj.formStat(date1, date2);
              }
              default: {
                throw new Error("No type set!");
              }
        }
    }
}